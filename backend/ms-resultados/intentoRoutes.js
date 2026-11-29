
const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const {
    obtenerActividadAutorizada
} = require("./academicoClient");

const {
    corregirActividad
} = require("./correccionClient");

const router = express.Router();

function idValido(valor) {
    return Number.isSafeInteger(valor) && valor > 0;
}

// Consultar los intentos de una actividad
router.get(
    "/actividades/:id",
    autenticar,
    autorizar("Estudiante"),
    async (req, res) => {

        const idActividad = Number(req.params.id);
        const idEstudiante = req.usuario.id;

        if (!idValido(idActividad)) {
            return res.status(400).json({
                mensaje: "Actividad invalida"
            });
        }

        try {

            const actividad =
                await obtenerActividadAutorizada(
                    idActividad,
                    req.headers.authorization
                );

            const intentos = db.prepare(`
                SELECT
                    i.id_intento,
                    i.numero_intento,
                    i.total_preguntas,
                    i.respuestas_correctas,
                    i.porcentaje,
                    i.fecha_intento

                FROM INTENTO_ACTIVIDAD i

                JOIN PROGRESO_UNIDAD p
                    ON p.id_progreso = i.id_progreso

                WHERE p.id_estudiante = ?
                  AND p.id_unidad = ?
                  AND i.id_actividad = ?

                ORDER BY i.numero_intento
            `).all(
                idEstudiante,
                actividad.id_unidad,
                idActividad
            );

            return res.json({
                id_actividad: idActividad,
                max_intentos: actividad.max_intentos,
                intentos_realizados: intentos.length,
                intentos_restantes: Math.max(
                    0,
                    actividad.max_intentos - intentos.length
                ),
                intentos
            });

        } catch (error) {

            console.error(
                "Error al consultar intentos:",
                error.message
            );

            return res.status(
                error.estado || 500
            ).json({
                mensaje: error.estado
                    ? error.message
                    : "Error al consultar intentos"
            });
        }
    }
);

// Registrar un nuevo intento de actividad
router.post(
    "/actividades/:id",
    autenticar,
    autorizar("Estudiante"),
    async (req, res) => {

        const idActividad = Number(req.params.id);
        const idEstudiante = req.usuario.id;
        const respuestas = req.body?.respuestas;

        if (
            !idValido(idActividad) ||
            !Array.isArray(respuestas) ||
            respuestas.length < 1 ||
            respuestas.length > 20 ||
            !respuestas.every(r =>
                idValido(r?.id_pregunta) &&
                idValido(r?.id_alternativa)
            )
        ) {
            return res.status(400).json({
                mensaje: "Respuestas invalidas"
            });
        }

        try {

            // Academico valida el acceso y corrige
            // las respuestas utilizando su base de datos.
            const correccion = await corregirActividad(
                idActividad,
                respuestas,
                req.headers.authorization
            );

            // Guardar todos los resultados en una transaccion.
            const registrarIntento = db.transaction(() => {

                db.prepare(`
                    INSERT OR IGNORE INTO PROGRESO_UNIDAD (
                        id_estudiante,
                        id_unidad
                    )
                    VALUES (?, ?)
                `).run(
                    idEstudiante,
                    correccion.id_unidad
                );

                const progreso = db.prepare(`
                    SELECT id_progreso
                    FROM PROGRESO_UNIDAD
                    WHERE id_estudiante = ?
                      AND id_unidad = ?
                `).get(
                    idEstudiante,
                    correccion.id_unidad
                );

                // Comprobar el limite de intentos
                const registro = db.prepare(`
                    SELECT COUNT(*) AS realizados
                    FROM INTENTO_ACTIVIDAD
                    WHERE id_progreso = ?
                      AND id_actividad = ?
                `).get(
                    progreso.id_progreso,
                    idActividad
                );

                if (
                    registro.realizados >=
                    correccion.max_intentos
                ) {

                    const error = new Error(
                        "Has alcanzado el limite de intentos"
                    );

                    error.estado = 409;

                    throw error;
                }

                const numeroIntento =
                    registro.realizados + 1;

                // Guardar el resultado
                const resultado = db.prepare(`
                    INSERT INTO INTENTO_ACTIVIDAD (
                        id_progreso,
                        id_actividad,
                        numero_intento,
                        total_preguntas,
                        respuestas_correctas,
                        porcentaje
                    )
                    VALUES (?, ?, ?, ?, ?, ?)
                `).run(
                    progreso.id_progreso,
                    idActividad,
                    numeroIntento,
                    correccion.total_preguntas,
                    correccion.respuestas_correctas,
                    correccion.porcentaje
                );

                const idIntento =
                    Number(resultado.lastInsertRowid);

                // Guardar las respuestas individuales
                const insertarRespuesta = db.prepare(`
                    INSERT INTO RESPUESTA (
                        id_intento,
                        id_pregunta,
                        id_alternativa,
                        es_correcta
                    )
                    VALUES (?, ?, ?, ?)
                `);

                for (const respuesta of correccion.respuestas) {

                    insertarRespuesta.run(
                        idIntento,
                        respuesta.id_pregunta,
                        respuesta.id_alternativa,
                        respuesta.es_correcta ? 1 : 0
                    );
                }

                // Actualizar el progreso
                db.prepare(`
                    UPDATE PROGRESO_UNIDAD
                    SET fecha_actualizacion = CURRENT_TIMESTAMP
                    WHERE id_progreso = ?
                `).run(progreso.id_progreso);

                // Si existe un informe validado,
                // debe revisarse nuevamente.
                db.prepare(`
                    UPDATE INFORME_PEDAGOGICO
                    SET
                        estado = 'PENDIENTE',
                        fecha_validacion = NULL,
                        id_docente = NULL
                    WHERE id_progreso = ?
                `).run(progreso.id_progreso);

                return {
                    id_intento: idIntento,
                    id_actividad: idActividad,
                    id_unidad: correccion.id_unidad,
                    numero_intento: numeroIntento,
                    total_preguntas:
                        correccion.total_preguntas,
                    respuestas_correctas:
                        correccion.respuestas_correctas,
                    porcentaje: correccion.porcentaje,
                    max_intentos: correccion.max_intentos,
                    intentos_restantes: Math.max(
                        0,
                        correccion.max_intentos - numeroIntento
                    ),
                    respuestas: correccion.respuestas
                };
            });

            // Evitar conflictos entre escrituras simultaneas
            const resultado = registrarIntento.immediate();

            return res.status(201).json({
                mensaje: "Intento registrado correctamente",
                ...resultado
            });

        } catch (error) {

            console.error(
                "Error al registrar intento:",
                error.message
            );

            return res.status(
                error.estado || 500
            ).json({
                mensaje: error.estado
                    ? error.message
                    : "Error al registrar el intento"
            });
        }
    }
);

module.exports = router;
