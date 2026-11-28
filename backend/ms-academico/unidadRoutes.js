
const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const router = express.Router();

// Obtener el catálogo académico para el docente
router.get(
    "/catalogos",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        try {
            const asignaturas = db.prepare(`
                SELECT id_asignatura, nombre
                FROM ASIGNATURA
                ORDER BY nombre
            `).all();

            const objetivos = db.prepare(`
                SELECT
                    id_oa,
                    id_asignatura,
                    codigo_oficial,
                    descripcion
                FROM OBJETIVO_APRENDIZAJE
                ORDER BY codigo_oficial
            `).all();

            return res.json({
                asignaturas,
                objetivos
            });

        } catch (error) {
            console.error("Error al consultar catálogos:", error);

            return res.status(500).json({
                mensaje: "No se pudieron obtener los catálogos"
            });
        }
    }
);

// Crear una unidad académica
router.post(
    "/",
    autenticar,
    autorizar("Docente"),
    (req, res) => {

        const {
            id_asignatura,
            id_oa,
            titulo,
            descripcion = ""
        } = req.body || {};

        // Validaciones de entrada
        if (
            !Number.isSafeInteger(id_asignatura) ||
            id_asignatura <= 0 ||
            !Number.isSafeInteger(id_oa) ||
            id_oa <= 0 ||
            typeof titulo !== "string" ||
            !titulo.trim() ||
            titulo.trim().length > 150 ||
            typeof descripcion !== "string" ||
            descripcion.trim().length > 2000
        ) {
            return res.status(400).json({
                mensaje: "Datos de la unidad no válidos"
            });
        }

        try {
            const crearUnidad = db.transaction(() => {

                // Validar que el OA pertenece a la asignatura
                const objetivo = db.prepare(`
                    SELECT id_oa
                    FROM OBJETIVO_APRENDIZAJE
                    WHERE id_oa = ?
                      AND id_asignatura = ?
                `).get(id_oa, id_asignatura);

                if (!objetivo) {
                    return {
                        codigo: 422,
                        mensaje: "El OA no pertenece a la asignatura"
                    };
                }

                // Evitar nombres repetidos del mismo docente
                const existente = db.prepare(`
                    SELECT id_unidad
                    FROM UNIDAD
                    WHERE id_docente = ?
                      AND id_asignatura = ?
                      AND titulo = ? COLLATE NOCASE
                `).get(
                    req.usuario.id,
                    id_asignatura,
                    titulo.trim()
                );

                if (existente) {
                    return {
                        codigo: 409,
                        mensaje: "Ya tienes una unidad con ese título"
                    };
                }

                // Crear unidad en BORRADOR
                const resultado = db.prepare(`
                    INSERT INTO UNIDAD (
                        id_asignatura,
                        id_docente,
                        titulo,
                        descripcion,
                        estado,
                        version
                    )
                    VALUES (?, ?, ?, ?, 'BORRADOR', 1)
                `).run(
                    id_asignatura,
                    req.usuario.id,
                    titulo.trim(),
                    descripcion.trim()
                );

                const idUnidad = Number(resultado.lastInsertRowid);

                // Asociar el objetivo de aprendizaje
                db.prepare(`
                    INSERT INTO UNIDAD_OA (id_unidad, id_oa)
                    VALUES (?, ?)
                `).run(idUnidad, id_oa);

                return {
                    codigo: 201,
                    mensaje: "Unidad creada correctamente",
                    unidad: {
                        id_unidad: idUnidad,
                        titulo: titulo.trim(),
                        id_asignatura,
                        id_oa,
                        id_docente: req.usuario.id,
                        estado: "BORRADOR",
                        version: 1
                    }
                };
            });

            const resultado = crearUnidad();

            return res.status(resultado.codigo).json(resultado);

        } catch (error) {
            console.error("Error al crear unidad:", error);

            return res.status(500).json({
                mensaje: "Error interno al crear la unidad"
            });
        }
    }
);

// Enviar una unidad a revisión UTP
router.post(
    "/:id/enviar-revision",
    autenticar,
    autorizar("Docente"),
    (req, res) => {

        const idUnidad = Number(req.params.id);

        if (!Number.isSafeInteger(idUnidad) || idUnidad <= 0) {
            return res.status(400).json({
                mensaje: "Identificador de unidad inválido"
            });
        }

        try {
            const enviar = db.transaction(() => {

                // Buscar la unidad
                const unidad = db.prepare(`
                    SELECT id_unidad, estado, id_docente
                    FROM UNIDAD
                    WHERE id_unidad = ?
                `).get(idUnidad);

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
                const info = db.prepare(`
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
                `).get(req.usuario.id, idUnidad);

                if (info.total === 0) {
                    return {
                        codigo: 400,
                        mensaje: "La unidad no tiene contenidos"
                    };
                }

                if (info.ajenos > 0) {
                    return {
                        codigo: 403,
                        mensaje: "Existen contenidos de otro docente"
                    };
                }

                // Cambiar estado de la unidad
                db.prepare(`
                    UPDATE UNIDAD
                    SET estado = 'EN_REVISION'
                    WHERE id_unidad = ?
                `).run(idUnidad);

                // Cambiar estado de sus contenidos
                db.prepare(`
                    UPDATE CONTENIDO
                    SET estado = 'EN_REVISION'
                    WHERE id_unidad_oa IN (
                        SELECT id_unidad_oa
                        FROM UNIDAD_OA
                        WHERE id_unidad = ?
                    )
                `).run(idUnidad);

                return {
                    codigo: 200,
                    mensaje: "Unidad enviada a revisión UTP"
                };
            });

            const resultado = enviar();

            return res.status(resultado.codigo).json({
                mensaje: resultado.mensaje
            });

        } catch (error) {
            console.error(error);

            return res.status(500).json({
                mensaje: "Error al enviar la unidad"
            });
        }
    }
);

// Unidades del docente y última observación de UTP.
router.get(
    "/mis",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        try {
            const unidades = db.prepare(`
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
            `).all(req.usuario.id);

            return res.json({ unidades });
        } catch (error) {
            console.error("Error al listar unidades del docente:", error);
            return res.status(500).json({ mensaje: "Error al consultar unidades" });
        }
    }
);

// Solo una unidad RECHAZADA puede habilitarse para corrección.
// Se incrementa la versión una vez, al comenzar una nueva ronda.
router.post(
    "/:id/iniciar-correccion",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        const idUnidad = Number(req.params.id);
        if (!Number.isSafeInteger(idUnidad) || idUnidad <= 0) {
            return res.status(400).json({ mensaje: "Identificador inválido" });
        }

        try {
            const corregir = db.transaction(() => {
                const unidad = db.prepare(`
                    SELECT id_unidad, id_docente, estado, version
                    FROM UNIDAD WHERE id_unidad = ?
                `).get(idUnidad);

                if (!unidad) return { codigo: 404, mensaje: "Unidad no encontrada" };
                if (unidad.id_docente !== req.usuario.id) {
                    return { codigo: 403, mensaje: "No puedes corregir otra unidad" };
                }
                if (unidad.estado !== "RECHAZADA") {
                    return { codigo: 409, mensaje: "Solo pueden corregirse unidades rechazadas" };
                }

                db.prepare(`
                    UPDATE UNIDAD
                    SET estado = 'BORRADOR', version = version + 1
                    WHERE id_unidad = ?
                `).run(idUnidad);

                db.prepare(`
                    UPDATE CONTENIDO SET estado = 'BORRADOR'
                    WHERE id_unidad_oa IN (
                        SELECT id_unidad_oa FROM UNIDAD_OA WHERE id_unidad = ?
                    )
                `).run(idUnidad);

                return {
                    codigo: 200,
                    mensaje: "Unidad habilitada para corrección",
                    estado: "BORRADOR",
                    version: unidad.version + 1
                };
            });

            const respuesta = corregir();
            return res.status(respuesta.codigo).json(respuesta);
        } catch (error) {
            console.error("Error al habilitar corrección:", error);
            return res.status(500).json({ mensaje: "Error al habilitar la corrección" });
        }
    }
);

module.exports = router;