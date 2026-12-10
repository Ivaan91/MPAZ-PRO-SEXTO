const express = require("express");
const db = require("./database");
const { autenticar, autorizar } = require("./authMiddleware");
const router = express.Router();
// Obtener identidades desde Usuarios; no cruzar bases directamente.
const USUARIOS_URL = (process.env.USUARIOS_URL || "http://127.0.0.1:3001").replace(/\/+$/, "");
async function obtenerDocentes(autorizacion) {
    let respuesta;
    try {
        respuesta = await fetch(`${USUARIOS_URL}/auth/docentes`, {
            headers: { Authorization: autorizacion }, signal: AbortSignal.timeout(5000)
        });
    } catch (error) {
        const fallo = new Error("Servicio de Usuarios no disponible"); fallo.estado = 503; throw fallo;
    }
    if (!respuesta.ok) {
        const fallo = new Error("No se pudo consultar docentes");
        fallo.estado = [401,403].includes(respuesta.status) ? respuesta.status : 503;
        throw fallo;
    }
    const datos = await respuesta.json();
    if (!Array.isArray(datos.docentes)) { const fallo = new Error("Respuesta de Usuarios inválida"); fallo.estado = 502; throw fallo; }
    return datos.docentes;
}

// Directorio de docentes con cantidad de unidades por estado.
router.get("/docentes", autenticar, autorizar("UTP"), async (req, res) => {
    try {
        const docentes = await obtenerDocentes(req.headers.authorization);
        const resumen = await db.prepare(`
            SELECT id_docente, COUNT(*) AS total_unidades,
                   SUM(CASE WHEN estado = 'EN_REVISION' THEN 1 ELSE 0 END) AS pendientes,
                   SUM(CASE WHEN estado = 'AUTORIZADA' THEN 1 ELSE 0 END) AS autorizadas,
                   SUM(CASE WHEN estado = 'BORRADOR' THEN 1 ELSE 0 END) AS borradores,
                   SUM(CASE WHEN estado = 'RECHAZADA' THEN 1 ELSE 0 END) AS rechazadas
            FROM UNIDAD WHERE id_docente IS NOT NULL GROUP BY id_docente
        `).all();
        const porDocente = new Map(resumen.map(r => [r.id_docente, r]));
        const asignadas = await db.prepare(`SELECT d.id_docente, a.nombre FROM DOCENTE_ASIGNATURA d JOIN ASIGNATURA a ON a.id_asignatura = d.id_asignatura`).all();
        const asignaturaPorDocente = new Map(asignadas.map(a => [a.id_docente, a.nombre]));
        return res.json({ docentes: docentes.map(d => {
            const r = porDocente.get(d.id_docente) || {};
            return { id_docente: d.id_docente, nombre: d.nombre, asignatura: asignaturaPorDocente.get(d.id_docente) || null,
                total_unidades: Number(r.total_unidades || 0), pendientes: Number(r.pendientes || 0),
                autorizadas: Number(r.autorizadas || 0), borradores: Number(r.borradores || 0), rechazadas: Number(r.rechazadas || 0) };
        }) });
    } catch (error) {
        console.error("Error en directorio UTP:", error.message);
        return res.status(error.estado || 500).json({ mensaje: error.estado ? error.message : "Error al consultar docentes" });
    }
});

// Detalle de un docente y sus unidades; acepta filtro de estado opcional.
router.get("/docentes/:id/unidades", autenticar, autorizar("UTP"), async (req, res) => {
    const id = Number(req.params.id);
    const estado = req.query.estado;
    if (!Number.isSafeInteger(id) || id <= 0 || (estado !== undefined && !["BORRADOR", "EN_REVISION", "AUTORIZADA", "RECHAZADA"].includes(estado))) {
        return res.status(400).json({ mensaje: "Docente o estado inválido" });
    }
    try {
        const docentes = await obtenerDocentes(req.headers.authorization);
        const docente = docentes.find(d => d.id_docente === id);
        if (!docente) return res.status(404).json({ mensaje: "Docente activo no encontrado" });
        const unidades = await db.prepare(`
            SELECT u.id_unidad, u.id_docente, u.titulo, u.descripcion, u.estado, u.version, a.nombre AS asignatura,
                   (SELECT COUNT(*) FROM CONTENIDO c JOIN UNIDAD_OA uo ON uo.id_unidad_oa = c.id_unidad_oa WHERE uo.id_unidad = u.id_unidad) AS total_contenidos,
                   (SELECT COUNT(*) FROM ACTIVIDAD ac WHERE ac.id_unidad = u.id_unidad) AS total_actividades
            FROM UNIDAD u JOIN ASIGNATURA a ON a.id_asignatura = u.id_asignatura
            WHERE u.id_docente = ? ${estado === undefined ? "" : "AND u.estado = ?"}
            ORDER BY CASE WHEN u.estado = 'EN_REVISION' THEN 0 ELSE 1 END, u.id_unidad DESC
        `).all(...(estado === undefined ? [id] : [id, estado]));
        return res.json({ docente, unidades: unidades.map(u => ({ ...u, total_contenidos: Number(u.total_contenidos), total_actividades: Number(u.total_actividades) })) });
    } catch (error) {
        console.error("Error en unidades UTP:", error.message);
        return res.status(error.estado || 500).json({ mensaje: error.estado ? error.message : "Error al consultar unidades" });
    }
});
// 1. Consultar unidades pendientes de revisión
router.get("/pendientes", autenticar, autorizar("UTP"), async (req, res) => {
    const unidades = (await db.prepare(`
            SELECT
                u.id_unidad,
                u.id_docente,
                u.titulo,
                u.version,
                u.estado,
                a.nombre AS asignatura
            FROM UNIDAD u
            JOIN ASIGNATURA a
                ON u.id_asignatura = a.id_asignatura
            WHERE u.estado = 'EN_REVISION'
            ORDER BY u.id_unidad
        `).all());
    res.json({ unidades });
});
// 2. Consultar los contenidos de una unidad
router.get("/unidades/:id", autenticar, autorizar("UTP"), async (req, res) => {
    const id = Number(req.params.id);
    if (!Number.isSafeInteger(id) || id <= 0) {
        return res.status(400).json({
            mensaje: "Identificador inválido"
        });
    }
    const unidad = (await db.prepare(`
            SELECT id_unidad, titulo, estado, version
            FROM UNIDAD
            WHERE id_unidad = ?
        `).get(id));
    if (!unidad) {
        return res.status(404).json({
            mensaje: "Unidad no encontrada"
        });
    }
    const contenidos = (await db.prepare(`
            SELECT
                c.id_contenido,
                c.titulo,
                c.explicacion,
                c.estado,
                c.id_docente
            FROM CONTENIDO c
            JOIN UNIDAD_OA uo
                ON c.id_unidad_oa = uo.id_unidad_oa
            WHERE uo.id_unidad = ?
            ORDER BY c.id_contenido
        `).all(id));
    res.json({ unidad, contenidos });
});
// 3. Autorizar o rechazar una unidad
router.post("/unidades/:id/decision", autenticar, autorizar("UTP"), async (req, res) => {
    const id = Number(req.params.id);
    const { resultado, observacion = "" } = req.body || {};
    if (!Number.isSafeInteger(id) ||
        id <= 0 ||
        !["AUTORIZADA", "RECHAZADA"].includes(resultado) ||
        typeof observacion !== "string" ||
        observacion.length > 2000 ||
        (resultado === "RECHAZADA" &&
            !observacion.trim())) {
        return res.status(400).json({
            mensaje: "Datos de revisión inválidos"
        });
    }
    try {
        const guardarDecision = db.transaction(async () => {
            const unidad = (await db.prepare(`
                    SELECT id_unidad, estado, version
                    FROM UNIDAD
                    WHERE id_unidad = ? FOR UPDATE
                `).get(id));
            if (!unidad) {
                return {
                    codigo: 404,
                    mensaje: "Unidad no encontrada"
                };
            }
            if (unidad.estado !== "EN_REVISION") {
                return {
                    codigo: 409,
                    mensaje: "La unidad no está en revisión"
                };
            }
            // Actualizar el estado de la unidad
            (await db.prepare(`
                    UPDATE UNIDAD
                    SET estado = ?
                    WHERE id_unidad = ?
                `).run(resultado, id));
            // Actualizar los contenidos de la unidad
            (await db.prepare(`
                    UPDATE CONTENIDO
                    SET estado = ?
                    WHERE id_unidad_oa IN (
                        SELECT id_unidad_oa
                        FROM UNIDAD_OA
                        WHERE id_unidad = ?
                    )
                `).run(resultado, id));
            // Registrar la revisión realizada por UTP
            const revision = (await db.prepare(`
                    INSERT INTO REVISION_UTP (
                        id_unidad,
                        id_utp,
                        version_unidad,
                        resultado,
                        observacion
                    )
                    VALUES (?, ?, ?, ?, ?)
                `).run(id, req.usuario.id, unidad.version, resultado, observacion.trim()));
            return {
                codigo: 200,
                mensaje: "Revisión registrada correctamente",
                id_revision: Number(revision.lastInsertRowid),
                estado: resultado
            };
        });
        const respuesta = (await guardarDecision());
        return res.status(respuesta.codigo).json(respuesta);
    }
    catch (error) {
        console.error("Error en revisión UTP:", error);
        return res.status(500).json({
            mensaje: "Error al registrar la revisión"
        });
    }
});
module.exports = router;
