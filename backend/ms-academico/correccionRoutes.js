
const express = require("express");
const crypto = require("node:crypto");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const router = express.Router();

// Validar identificadores
function idValido(valor) {
    return Number.isSafeInteger(valor) && valor > 0;
}

// Proteger la comunicacion entre microservicios
function autenticarServicio(req, res, next) {

    const claveEsperada =
        process.env.INTERNAL_API_KEY;

    const claveRecibida =
        req.headers["x-internal-key"];

    if (!claveEsperada || claveEsperada.length < 32) {

        return res.status(503).json({
            mensaje: "Comunicacion interna no configurada"
        });
    }

    if (typeof claveRecibida !== "string") {

        return res.status(403).json({
            mensaje: "Acceso interno denegado"
        });
    }

    const esperada = Buffer.from(claveEsperada);
    const recibida = Buffer.from(claveRecibida);

    if (
        esperada.length !== recibida.length ||
        !crypto.timingSafeEqual(esperada, recibida)
    ) {

        return res.status(403).json({
            mensaje: "Acceso interno denegado"
        });
    }

    next();
}

// Corregir las respuestas de una actividad
router.post(
    "/actividades/:id/corregir",
    autenticarServicio,
    autenticar,
    autorizar("Estudiante"),
    (req, res) => {

        const idActividad = Number(req.params.id);
        const idEstudiante = req.usuario.id;

        const respuestas = req.body?.respuestas;

        if (
            !idValido(idActividad) ||
            !Array.isArray(respuestas) ||
            respuestas.length < 1 ||
            respuestas.length > 20
        ) {

            return res.status(400).json({
                mensaje: "Datos de actividad invalidos"
            });
        }

        try {

            // Comprobar que la actividad este
            // autorizada y asignada al estudiante
            const actividad = db.prepare(`
                SELECT
                    ac.id_actividad,
                    ac.id_unidad,
                    ac.titulo,
                    ac.max_intentos

                FROM ACTIVIDAD ac

                JOIN UNIDAD u
                    ON u.id_unidad = ac.id_unidad

                WHERE ac.id_actividad = ?
                  AND u.estado = 'AUTORIZADA'

                  AND EXISTS (
                      SELECT 1
                      FROM ASIGNACION_UNIDAD au
                      WHERE au.id_unidad = u.id_unidad
                        AND au.id_estudiante = ?
                  )
            `).get(
                idActividad,
                idEstudiante
            );

            if (!actividad) {

                return res.status(403).json({
                    mensaje: "Actividad no disponible"
                });
            }

            // Obtener todas las preguntas
            const preguntas = db.prepare(`
                SELECT id_pregunta
                FROM PREGUNTA
                WHERE id_actividad = ?
                ORDER BY orden
            `).all(idActividad);

            if (preguntas.length === 0) {

                return res.status(409).json({
                    mensaje: "La actividad no tiene preguntas"
                });
            }

            if (respuestas.length !== preguntas.length) {

                return res.status(400).json({
                    mensaje: "Debes responder todas las preguntas"
                });
            }

            const preguntasValidas = new Set(
                preguntas.map(p => p.id_pregunta)
            );

            const preguntasRespondidas = new Set();

            const buscarAlternativa = db.prepare(`
                SELECT
                    id_alternativa,
                    es_correcta
                FROM ALTERNATIVA
                WHERE id_alternativa = ?
                  AND id_pregunta = ?
            `);

            const correcciones = [];

            let correctas = 0;

            for (const respuesta of respuestas) {

                const idPregunta =
                    respuesta?.id_pregunta;

                const idAlternativa =
                    respuesta?.id_alternativa;

                if (
                    !idValido(idPregunta) ||
                    !idValido(idAlternativa) ||
                    !preguntasValidas.has(idPregunta) ||
                    preguntasRespondidas.has(idPregunta)
                ) {

                    return res.status(400).json({
                        mensaje: "Respuesta o pregunta invalida"
                    });
                }

                const alternativa =
                    buscarAlternativa.get(
                        idAlternativa,
                        idPregunta
                    );

                if (!alternativa) {

                    return res.status(400).json({
                        mensaje: "Alternativa no valida"
                    });
                }

                preguntasRespondidas.add(idPregunta);

                const esCorrecta =
                    alternativa.es_correcta === 1;

                if (esCorrecta) {
                    correctas++;
                }

                correcciones.push({
                    id_pregunta: idPregunta,
                    id_alternativa: idAlternativa,
                    es_correcta: esCorrecta
                });
            }

            const porcentaje = Math.round(
                correctas * 100 / preguntas.length
            );

            return res.json({
                id_actividad: actividad.id_actividad,
                id_unidad: actividad.id_unidad,
                max_intentos: actividad.max_intentos,
                total_preguntas: preguntas.length,
                respuestas_correctas: correctas,
                porcentaje,
                respuestas: correcciones
            });

        } catch (error) {

            console.error(
                "Error al corregir actividad:",
                error
            );

            return res.status(500).json({
                mensaje: "Error al corregir la actividad"
            });
        }
    }
);

module.exports = router;
