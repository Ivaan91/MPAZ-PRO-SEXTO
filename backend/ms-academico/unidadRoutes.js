const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const router = express.Router();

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
                    SELECT id_unidad, estado
                    FROM UNIDAD
                    WHERE id_unidad = ?
                `).get(idUnidad);

                if (!unidad) {
                    return {
                        codigo: 404,
                        mensaje: "Unidad no encontrada"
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

module.exports = router;