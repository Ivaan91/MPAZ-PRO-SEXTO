const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const router = express.Router();

// Consultar únicamente los contenidos asignados
// y autorizados para el estudiante autenticado.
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

                FROM ASIGNACION_UNIDAD au

                JOIN UNIDAD u
                    ON u.id_unidad = au.id_unidad

                JOIN ASIGNATURA a
                    ON a.id_asignatura = u.id_asignatura

                JOIN UNIDAD_OA uo
                    ON uo.id_unidad = u.id_unidad

                JOIN OBJETIVO_APRENDIZAJE oa
                    ON oa.id_oa = uo.id_oa

                JOIN CONTENIDO c
                    ON c.id_unidad_oa = uo.id_unidad_oa

                WHERE au.id_estudiante = ?
                  AND u.estado = 'AUTORIZADA'
                  AND c.estado = 'AUTORIZADA'
                  AND oa.id_asignatura = u.id_asignatura

                ORDER BY
                    a.nombre,
                    u.id_unidad,
                    c.id_contenido
            `).all(req.usuario.id);

            return res.json({
                mensaje: "Contenidos disponibles",
                contenidos
            });

        } catch (error) {
            console.error(
                "Error al consultar contenidos:",
                error
            );

            return res.status(500).json({
                mensaje:
                    "Error al obtener los contenidos"
            });
        }
    }
);

module.exports = router;