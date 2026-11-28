const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const router = express.Router();

// Consultar contenidos autorizados para estudiantes
router.get(
    "/contenidos",
    autenticar,
    autorizar("Estudiante"),
    (req, res) => {

        try {
            const contenidos = db.prepare(`
                SELECT
                    c.id_contenido,
                    c.titulo,
                    c.explicacion,
                    c.ejemplo,
                    c.idea_clave,
                    a.nombre AS asignatura,
                    u.id_unidad,
                    u.titulo AS unidad,
                    oa.codigo_oficial AS objetivo,
                    c.estado
                FROM CONTENIDO c
                INNER JOIN UNIDAD_OA uo
                    ON c.id_unidad_oa = uo.id_unidad_oa
                INNER JOIN UNIDAD u
                    ON uo.id_unidad = u.id_unidad
                INNER JOIN ASIGNATURA a
                    ON u.id_asignatura = a.id_asignatura
                INNER JOIN OBJETIVO_APRENDIZAJE oa
                    ON uo.id_oa = oa.id_oa
                WHERE u.estado = 'AUTORIZADA'
                  AND c.estado = 'AUTORIZADA'
                  AND u.id_asignatura = oa.id_asignatura
                ORDER BY a.nombre, u.id_unidad, c.id_contenido
            `).all();

            res.json({
                mensaje: "Contenidos disponibles",
                contenidos
            });

        } catch (error) {
            console.error(
                "Error al consultar contenidos:",
                error
            );

            res.status(500).json({
                mensaje: "Error al obtener los contenidos"
            });
        }
    }
);

module.exports = router;