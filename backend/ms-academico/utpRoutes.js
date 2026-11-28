const express = require("express");
const db = require("./database");
const { autenticar, autorizar } = require("./authMiddleware");

const router = express.Router();

// 1. Consultar unidades pendientes de revisión
router.get(
    "/pendientes",
    autenticar,
    autorizar("UTP"),
    (req, res) => {

        const unidades = db.prepare(`
            SELECT
                u.id_unidad,
                u.titulo,
                u.version,
                u.estado,
                a.nombre AS asignatura
            FROM UNIDAD u
            JOIN ASIGNATURA a
                ON u.id_asignatura = a.id_asignatura
            WHERE u.estado = 'EN_REVISION'
            ORDER BY u.id_unidad
        `).all();

        res.json({ unidades });
    }
);

// 2. Consultar los contenidos de una unidad
router.get(
    "/unidades/:id",
    autenticar,
    autorizar("UTP"),
    (req, res) => {

        const id = Number(req.params.id);

        if (!Number.isSafeInteger(id) || id <= 0) {
            return res.status(400).json({
                mensaje: "Identificador inválido"
            });
        }

        const unidad = db.prepare(`
            SELECT id_unidad, titulo, estado, version
            FROM UNIDAD
            WHERE id_unidad = ?
        `).get(id);

        if (!unidad) {
            return res.status(404).json({
                mensaje: "Unidad no encontrada"
            });
        }

        const contenidos = db.prepare(`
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
        `).all(id);

        res.json({ unidad, contenidos });
    }
);

// 3. Autorizar o rechazar una unidad
router.post(
    "/unidades/:id/decision",
    autenticar,
    autorizar("UTP"),
    (req, res) => {

        const id = Number(req.params.id);
        const {
            resultado,
            observacion = ""
        } = req.body || {};

        if (
            !Number.isSafeInteger(id) ||
            id <= 0 ||
            !["AUTORIZADA", "RECHAZADA"].includes(resultado) ||
            typeof observacion !== "string" ||
            observacion.length > 2000 ||
            (resultado === "RECHAZADA" &&
                !observacion.trim())
        ) {
            return res.status(400).json({
                mensaje: "Datos de revisión inválidos"
            });
        }

        try {
            const guardarDecision = db.transaction(() => {

                const unidad = db.prepare(`
                    SELECT id_unidad, estado, version
                    FROM UNIDAD
                    WHERE id_unidad = ?
                `).get(id);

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
                db.prepare(`
                    UPDATE UNIDAD
                    SET estado = ?
                    WHERE id_unidad = ?
                `).run(resultado, id);

                // Actualizar los contenidos de la unidad
                db.prepare(`
                    UPDATE CONTENIDO
                    SET estado = ?
                    WHERE id_unidad_oa IN (
                        SELECT id_unidad_oa
                        FROM UNIDAD_OA
                        WHERE id_unidad = ?
                    )
                `).run(resultado, id);

                // Registrar la revisión realizada por UTP
                const revision = db.prepare(`
                    INSERT INTO REVISION_UTP (
                        id_unidad,
                        id_utp,
                        version_unidad,
                        resultado,
                        observacion
                    )
                    VALUES (?, ?, ?, ?, ?)
                `).run(
                    id,
                    req.usuario.id,
                    unidad.version,
                    resultado,
                    observacion.trim()
                );

                return {
                    codigo: 200,
                    mensaje: "Revisión registrada correctamente",
                    id_revision: Number(revision.lastInsertRowid),
                    estado: resultado
                };
            });

            const respuesta = guardarDecision();

            return res.status(respuesta.codigo).json(respuesta);

        } catch (error) {
            console.error("Error en revisión UTP:", error);

            return res.status(500).json({
                mensaje: "Error al registrar la revisión"
            });
        }
    }
);

module.exports = router;