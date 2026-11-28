const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const router = express.Router();

// Crear un contenido educativo
router.post(
    "/",
    autenticar,
    autorizar("Docente"),
    (req, res) => {

        const {
            id_unidad,
            id_oa,
            titulo,
            explicacion
        } = req.body || {};

        // Validar los datos recibidos
        if (
            !Number.isSafeInteger(id_unidad) ||
            id_unidad <= 0 ||
            !Number.isSafeInteger(id_oa) ||
            id_oa <= 0 ||
            typeof titulo !== "string" ||
            !titulo.trim() ||
            titulo.trim().length > 150 ||
            typeof explicacion !== "string" ||
            !explicacion.trim()
        ) {
            return res.status(400).json({
                mensaje: "Datos del contenido no válidos"
            });
        }

        try {
            // Buscar la relación Unidad - OA
            const relacion = db.prepare(`
                SELECT
                    uo.id_unidad_oa,
                    u.estado AS estado_unidad
                FROM UNIDAD_OA uo
                JOIN UNIDAD u
                    ON u.id_unidad = uo.id_unidad
                JOIN OBJETIVO_APRENDIZAJE oa
                    ON oa.id_oa = uo.id_oa
                WHERE uo.id_unidad = ?
                  AND uo.id_oa = ?
                  AND u.id_asignatura = oa.id_asignatura
            `).get(id_unidad, id_oa);

            if (!relacion) {
                return res.status(404).json({
                    mensaje: "La unidad y el OA no están relacionados"
                });
            }

            if (relacion.estado_unidad !== "BORRADOR") {
                return res.status(409).json({
                    mensaje: "La unidad no permite nuevos contenidos en su estado actual"
                });
            }

            // El docente se obtiene del JWT validado
            const idDocente = req.usuario.id;

            // Guardar el contenido en SQLite
            const resultado = db.prepare(`
                INSERT INTO CONTENIDO (
                    id_unidad_oa,
                    id_docente,
                    titulo,
                    explicacion,
                    origen,
                    estado
                )
                VALUES (?, ?, ?, ?, ?, ?)
            `).run(
                relacion.id_unidad_oa,
                idDocente,
                titulo.trim(),
                explicacion.trim(),
                "DOCENTE",
                "BORRADOR"
            );

            return res.status(201).json({
                mensaje: "Contenido creado correctamente",
                contenido: {
                    id: Number(resultado.lastInsertRowid),
                    titulo: titulo.trim(),
                    id_docente: idDocente,
                    estado: "BORRADOR"
                }
            });

        } catch (error) {
            console.error("Error al crear contenido:", error);

            return res.status(500).json({
                mensaje: "Error interno al guardar el contenido"
            });
        }
    }
);

// Consultar contenidos creados por el docente
router.get(
    "/mis",
    autenticar,
    autorizar("Docente"),
    (req, res) => {

        const contenidos = db.prepare(`
            SELECT
                id_contenido,
                titulo,
                explicacion,
                estado,
                origen
            FROM CONTENIDO
            WHERE id_docente = ?
            ORDER BY id_contenido DESC
        `).all(req.usuario.id);

        res.json({ contenidos });
    }
);

module.exports = router;

// Consultar unidades en borrador para crear contenidos
router.get(
    "/opciones",
    autenticar,
    autorizar("Docente"),
    (req, res) => {
        try {
            const opciones = db.prepare(`
                SELECT
                    u.id_unidad,
                    u.titulo AS unidad,
                    oa.id_oa,
                    oa.codigo_oficial AS objetivo,
                    a.nombre AS asignatura
                FROM UNIDAD u
                JOIN ASIGNATURA a
                    ON a.id_asignatura = u.id_asignatura
                JOIN UNIDAD_OA uo
                    ON uo.id_unidad = u.id_unidad
                JOIN OBJETIVO_APRENDIZAJE oa
                    ON oa.id_oa = uo.id_oa
                WHERE u.estado = 'BORRADOR'
                  AND oa.id_asignatura = u.id_asignatura
                ORDER BY a.nombre, u.id_unidad
            `).all();

            res.json({ opciones });

        } catch (error) {
            console.error(error);

            res.status(500).json({
                mensaje: "Error al consultar unidades"
            });
        }
    }
);