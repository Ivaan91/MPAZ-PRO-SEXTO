const express = require("express");
const db = require("./database");
const { autenticar, autorizar } = require("./authMiddleware");
const router = express.Router();
// Obtener el catálogo académico para el docente
router.get("/catalogos", autenticar, autorizar("Docente"), async (req, res) => {
    try {
        const asignaturas = (await db.prepare(`
                SELECT a.id_asignatura, a.nombre
                FROM ASIGNATURA a JOIN DOCENTE_ASIGNATURA d ON d.id_asignatura = a.id_asignatura
                WHERE d.id_docente = ? ORDER BY a.nombre
            `).all(req.usuario.id));
        const objetivos = (await db.prepare(`
                SELECT
                    id_oa,
                    id_asignatura,
                    codigo_oficial,
                    descripcion
                FROM OBJETIVO_APRENDIZAJE o
                WHERE EXISTS (SELECT 1 FROM DOCENTE_ASIGNATURA d WHERE d.id_asignatura = o.id_asignatura AND d.id_docente = ?)
                ORDER BY codigo_oficial
            `).all(req.usuario.id));
        return res.json({
            asignaturas,
            objetivos
        });
    }
    catch (error) {
        console.error("Error al consultar catálogos:", error);
        return res.status(500).json({
            mensaje: "No se pudieron obtener los catálogos"
        });
    }
});
// Catálogo de asignaturas visible al estudiante, sin exponer unidades no asignadas.
router.get("/asignaturas-estudiante", autenticar, autorizar("Estudiante"), async (req, res) => {
    try {
        const asignaturas = await db.prepare("SELECT id_asignatura, nombre FROM ASIGNATURA ORDER BY nombre").all();
        return res.json({ asignaturas, objetivos: [] });
    } catch (error) {
        console.error("Error al consultar asignaturas:", error);
        return res.status(500).json({ mensaje: "No se pudieron obtener las asignaturas" });
    }
});
// Crear una unidad académica
router.post("/", autenticar, autorizar("Docente"), async (req, res) => {
    const { id_asignatura, id_oa, titulo, descripcion = "" } = req.body || {};
    // Validaciones de entrada
    if (!Number.isSafeInteger(id_asignatura) ||
        id_asignatura <= 0 ||
        !Number.isSafeInteger(id_oa) ||
        id_oa <= 0 ||
        typeof titulo !== "string" ||
        !titulo.trim() ||
        titulo.trim().length > 150 ||
        typeof descripcion !== "string" ||
        descripcion.trim().length > 2000) {
        return res.status(400).json({
            mensaje: "Datos de la unidad no válidos"
        });
    }
    try {
        const crearUnidad = db.transaction(async () => {
            // Bloquear la asignación para serializar la numeración por asignatura.
            const permiso = await db.prepare(`SELECT id_asignatura FROM DOCENTE_ASIGNATURA
                WHERE id_asignatura = ? AND id_docente = ? FOR UPDATE`).get(id_asignatura, req.usuario.id);
            if (!permiso) return { codigo: 403, mensaje: "No tienes asignada esta asignatura" };
            const titulos = await db.prepare('SELECT titulo FROM UNIDAD WHERE id_asignatura = ?').all(id_asignatura);
            const tema = titulo.trim().replace(/^Unidad\s+\d+\s*:\s*/i, '').trim();
            if (!tema) return { codigo: 400, mensaje: "Escribe el tema de la unidad" };
            const siguiente = 1 + Math.max(0, ...titulos.map(u => Number(/^Unidad (\d+): /.exec(u.titulo)?.[1] || 0)));
            const tituloNumerado = `Unidad ${siguiente}: ${tema}`;
            // Validar que el OA pertenece a la asignatura
            const objetivo = (await db.prepare(`
                    SELECT id_oa
                    FROM OBJETIVO_APRENDIZAJE
                    WHERE id_oa = ?
                      AND id_asignatura = ?
                `).get(id_oa, id_asignatura));
            if (!objetivo) {
                return {
                    codigo: 422,
                    mensaje: "El OA no pertenece a la asignatura"
                };
            }
            if (titulos.some(u => u.titulo.replace(/^Unidad \d+: /, '').toLocaleLowerCase('es') === tema.toLocaleLowerCase('es'))) {
                return { codigo: 409, mensaje: "Ya tienes una unidad con ese tema" };
            }
            // Crear unidad en BORRADOR
            const resultado = (await db.prepare(`
                    INSERT INTO UNIDAD (
                        id_asignatura,
                        id_docente,
                        titulo,
                        descripcion,
                        estado,
                        version
                    )
                    VALUES (?, ?, ?, ?, 'BORRADOR', 1)
                `).run(id_asignatura, req.usuario.id, tituloNumerado, descripcion.trim()));
            const idUnidad = Number(resultado.lastInsertRowid);
            // Asociar el objetivo de aprendizaje
            (await db.prepare(`
                    INSERT INTO UNIDAD_OA (id_unidad, id_oa)
                    VALUES (?, ?)
                `).run(idUnidad, id_oa));
            return {
                codigo: 201,
                mensaje: "Unidad creada correctamente",
                unidad: {
                    id_unidad: idUnidad,
                    titulo: tituloNumerado,
                    id_asignatura,
                    id_oa,
                    id_docente: req.usuario.id,
                    estado: "BORRADOR",
                    version: 1
                }
            };
        });
        const resultado = (await crearUnidad());
        return res.status(resultado.codigo).json(resultado);
    }
    catch (error) {
        console.error("Error al crear unidad:", error);
        return res.status(500).json({
            mensaje: "Error interno al crear la unidad"
        });
    }
});
// Enviar una unidad a revisión UTP
router.post("/:id/enviar-revision", autenticar, autorizar("Docente"), async (req, res) => {
    const idUnidad = Number(req.params.id);
    if (!Number.isSafeInteger(idUnidad) || idUnidad <= 0) {
        return res.status(400).json({
            mensaje: "Identificador de unidad inválido"
        });
    }
    try {
        const enviar = db.transaction(async () => {
            // Buscar la unidad
            const unidad = (await db.prepare(`
                    SELECT id_unidad, estado, id_docente
                    FROM UNIDAD
                    WHERE id_unidad = ? FOR UPDATE
                `).get(idUnidad));
            if (!unidad) {
                return {
                    codigo: 404,
                    mensaje: "Unidad no encontrada"
                };
            }
            if (unidad.id_docente !== req.usuario.id) {
                return {
                    codigo: 403,
                    mensaje: "No puedes enviar unidades de otro docente"
                };
            }
            if (unidad.estado !== "BORRADOR") {
                return {
                    codigo: 409,
                    mensaje: "La unidad no está en borrador"
                };
            }
            // Verificar que tenga contenidos
            // y que pertenezcan al docente
            const info = (await db.prepare(`
                    SELECT
                        COUNT(*) AS total,
                        COALESCE(
                            SUM(
                                CASE
                                    WHEN c.id_docente != ? THEN 1
                                    ELSE 0
                                END
                            ), 0
                        ) AS ajenos
                    FROM CONTENIDO c
                    JOIN UNIDAD_OA uo
                        ON c.id_unidad_oa = uo.id_unidad_oa
                    WHERE uo.id_unidad = ?
                `).get(req.usuario.id, idUnidad));
            if (Number(info.total) === 0) {
                return {
                    codigo: 400,
                    mensaje: "La unidad no tiene contenidos"
                };
            }
            if (Number(info.ajenos) > 0) {
                return {
                    codigo: 403,
                    mensaje: "Existen contenidos de otro docente"
                };
            }
            // Cambiar estado de la unidad
            (await db.prepare(`
                    UPDATE UNIDAD
                    SET estado = 'EN_REVISION'
                    WHERE id_unidad = ?
                `).run(idUnidad));
            // Cambiar estado de sus contenidos
            (await db.prepare(`
                    UPDATE CONTENIDO
                    SET estado = 'EN_REVISION'
                    WHERE id_unidad_oa IN (
                        SELECT id_unidad_oa
                        FROM UNIDAD_OA
                        WHERE id_unidad = ?
                    )
                `).run(idUnidad));
            return {
                codigo: 200,
                mensaje: "Unidad enviada a revisión UTP"
            };
        });
        const resultado = (await enviar());
        return res.status(resultado.codigo).json({
            mensaje: resultado.mensaje
        });
    }
    catch (error) {
        console.error(error);
        return res.status(500).json({
            mensaje: "Error al enviar la unidad"
        });
    }
});
// Unidades del docente y última observación de UTP.
router.get("/mis", autenticar, autorizar("Docente"), async (req, res) => {
    try {
        const unidades = (await db.prepare(`
                SELECT
                    u.id_unidad, u.titulo, u.estado, u.version,
                    a.nombre AS asignatura,
                    (SELECT r.observacion
                     FROM REVISION_UTP r
                     WHERE r.id_unidad = u.id_unidad
                     ORDER BY r.id_revision DESC LIMIT 1) AS observacion,
                    (SELECT r.resultado
                     FROM REVISION_UTP r
                     WHERE r.id_unidad = u.id_unidad
                     ORDER BY r.id_revision DESC LIMIT 1) AS resultado_ultima_revision,
                    (SELECT COUNT(*) FROM CONTENIDO c
                     JOIN UNIDAD_OA uo ON uo.id_unidad_oa = c.id_unidad_oa
                     WHERE uo.id_unidad = u.id_unidad) AS total_contenidos
                FROM UNIDAD u
                JOIN ASIGNATURA a ON a.id_asignatura = u.id_asignatura
                WHERE u.id_docente = ?
                ORDER BY u.id_unidad DESC
            `).all(req.usuario.id));
        return res.json({ unidades });
    }
    catch (error) {
        console.error("Error al listar unidades del docente:", error);
        return res.status(500).json({ mensaje: "Error al consultar unidades" });
    }
});
// Solo una unidad RECHAZADA puede habilitarse para corrección.
// Se incrementa la versión una vez, al comenzar una nueva ronda.
router.post("/:id/iniciar-correccion", autenticar, autorizar("Docente"), async (req, res) => {
    const idUnidad = Number(req.params.id);
    if (!Number.isSafeInteger(idUnidad) || idUnidad <= 0) {
        return res.status(400).json({ mensaje: "Identificador inválido" });
    }
    try {
        const corregir = db.transaction(async () => {
            const unidad = (await db.prepare(`
                    SELECT id_unidad, id_docente, estado, version
                    FROM UNIDAD WHERE id_unidad = ? FOR UPDATE
                `).get(idUnidad));
            if (!unidad)
                return { codigo: 404, mensaje: "Unidad no encontrada" };
            if (unidad.id_docente !== req.usuario.id) {
                return { codigo: 403, mensaje: "No puedes corregir otra unidad" };
            }
            if (unidad.estado !== "RECHAZADA") {
                return { codigo: 409, mensaje: "Solo pueden corregirse unidades rechazadas" };
            }
            (await db.prepare(`
                    UPDATE UNIDAD
                    SET estado = 'BORRADOR', version = version + 1
                    WHERE id_unidad = ?
                `).run(idUnidad));
            (await db.prepare(`
                    UPDATE CONTENIDO SET estado = 'BORRADOR'
                    WHERE id_unidad_oa IN (
                        SELECT id_unidad_oa FROM UNIDAD_OA WHERE id_unidad = ?
                    )
                `).run(idUnidad));
            return {
                codigo: 200,
                mensaje: "Unidad habilitada para corrección",
                estado: "BORRADOR",
                version: unidad.version + 1
            };
        });
        const respuesta = (await corregir());
        return res.status(respuesta.codigo).json(respuesta);
    }
    catch (error) {
        console.error("Error al habilitar corrección:", error);
        return res.status(500).json({ mensaje: "Error al habilitar la corrección" });
    }
});
module.exports = router;
