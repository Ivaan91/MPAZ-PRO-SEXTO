
const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const {
    obtenerContenidoAutorizado,
    obtenerContenidosEstudiante,
    obtenerActividadesEstudiante
} = require("./academicoClient");

const router = express.Router();

// Registrar un contenido como completado
router.post(
    "/contenidos/:id/completar",
    autenticar,
    autorizar("Estudiante"),
    async (req, res) => {

        const idContenido = Number(req.params.id);
        const idEstudiante = req.usuario.id;

        if (
            !Number.isSafeInteger(idContenido) ||
            idContenido <= 0
        ) {
            return res.status(400).json({
                mensaje: "Identificador de contenido invalido"
            });
        }

        try {

            // Verificar que el contenido este autorizado
            // y asignado al estudiante autenticado
            const contenido =
                await obtenerContenidoAutorizado(
                    idContenido,
                    req.headers.authorization
                );

            const idUnidad = contenido.id_unidad;

            // Guardar el progreso en una transaccion
            const completar = db.transaction(() => {

                db.prepare(`
                    INSERT OR IGNORE INTO PROGRESO_UNIDAD (
                        id_estudiante,
                        id_unidad
                    )
                    VALUES (?, ?)
                `).run(
                    idEstudiante,
                    idUnidad
                );

                const progreso = db.prepare(`
                    SELECT id_progreso
                    FROM PROGRESO_UNIDAD
                    WHERE id_estudiante = ?
                      AND id_unidad = ?
                `).get(
                    idEstudiante,
                    idUnidad
                );

                const resultado = db.prepare(`
                    INSERT OR IGNORE INTO PROGRESO_CONTENIDO (
                        id_progreso,
                        id_contenido
                    )
                    VALUES (?, ?)
                `).run(
                    progreso.id_progreso,
                    idContenido
                );

                if (resultado.changes > 0) {

                    db.prepare(`
                        UPDATE PROGRESO_UNIDAD
                        SET fecha_actualizacion = CURRENT_TIMESTAMP
                        WHERE id_progreso = ?
                    `).run(progreso.id_progreso);
                }

                return {
                    registrado: resultado.changes > 0,
                    id_progreso: progreso.id_progreso
                };
            });

            const resultado = completar();

            return res.status(
                resultado.registrado ? 201 : 200
            ).json({
                mensaje: resultado.registrado
                    ? "Contenido completado correctamente"
                    : "El contenido ya estaba completado",

                id_progreso: resultado.id_progreso,
                id_unidad: idUnidad,
                id_contenido: idContenido,
                completado: true
            });

        } catch (error) {

            console.error(
                "Error al registrar progreso:",
                error.message
            );

            return res.status(
                error.estado || 500
            ).json({
                mensaje: error.estado
                    ? error.message
                    : "Error al registrar el progreso"
            });
        }
    }
);

// Consultar el progreso del estudiante autenticado
router.get(
    "/mis",
    autenticar,
    autorizar("Estudiante"),
    async (req, res) => {

        try {

            const autorizacion =
                req.headers.authorization;

            const idEstudiante =
                req.usuario.id;

            // Consultar datos academicos disponibles
            const [contenidos, actividades] =
                await Promise.all([
                    obtenerContenidosEstudiante(
                        autorizacion
                    ),
                    obtenerActividadesEstudiante(
                        autorizacion
                    )
                ]);

            // Agrupar los elementos por unidad
            const unidades = new Map();

            for (const elemento of [
                ...contenidos,
                ...actividades
            ]) {

                if (!unidades.has(elemento.id_unidad)) {

                    unidades.set(elemento.id_unidad, {
                        id_unidad: elemento.id_unidad,
                        unidad: elemento.unidad,
                        asignatura: elemento.asignatura
                    });
                }
            }

            // Consultar el progreso guardado
            const buscarProgreso = db.prepare(`
                SELECT id_progreso
                FROM PROGRESO_UNIDAD
                WHERE id_estudiante = ?
                  AND id_unidad = ?
            `);

            const buscarContenidos = db.prepare(`
                SELECT id_contenido
                FROM PROGRESO_CONTENIDO
                WHERE id_progreso = ?
            `);

            const buscarIntentos = db.prepare(`
                SELECT
                    id_actividad,
                    COUNT(*) AS intentos_realizados
                FROM INTENTO_ACTIVIDAD
                WHERE id_progreso = ?
                GROUP BY id_actividad
            `);

            const progresoUnidades = [];

            for (const unidad of unidades.values()) {

                const progreso = buscarProgreso.get(
                    idEstudiante,
                    unidad.id_unidad
                );

                const contenidosUnidad = contenidos.filter(
                    c => c.id_unidad === unidad.id_unidad
                );

                const actividadesUnidad = actividades.filter(
                    a => a.id_unidad === unidad.id_unidad
                );

                const contenidosPermitidos = new Set(
                    contenidosUnidad.map(
                        c => c.id_contenido
                    )
                );

                const contenidosCompletados = progreso

                    ? buscarContenidos
                        .all(progreso.id_progreso)
                        .map(c => c.id_contenido)
                        .filter(id =>
                            contenidosPermitidos.has(id)
                        )

                    : [];

                const intentos = progreso

                    ? buscarIntentos.all(
                        progreso.id_progreso
                    )

                    : [];

                const estadoActividades =
                    actividadesUnidad.map(actividad => {

                        const registro = intentos.find(
                            i => i.id_actividad ===
                                actividad.id_actividad
                        );

                        const realizados =
                            registro?.intentos_realizados || 0;

                        return {
                            id_actividad:
                                actividad.id_actividad,

                            intentos_realizados:
                                realizados,

                            max_intentos:
                                actividad.max_intentos,

                            intentos_restantes:
                                Math.max(
                                    0,
                                    actividad.max_intentos -
                                    realizados
                                ),

                            completada: realizados > 0
                        };
                    });

                const actividadesCompletadas =
                    estadoActividades.filter(
                        a => a.completada
                    ).length;

                const totalElementos =
                    contenidosPermitidos.size +
                    actividadesUnidad.length;

                const elementosCompletados =
                    contenidosCompletados.length +
                    actividadesCompletadas;

                const porcentaje = totalElementos > 0

                    ? Math.round(
                        elementosCompletados *
                        100 / totalElementos
                    )

                    : 0;

                progresoUnidades.push({
                    ...unidad,

                    total_contenidos:
                        contenidosPermitidos.size,

                    contenidos_completados:
                        contenidosCompletados,

                    total_actividades:
                        actividadesUnidad.length,

                    actividades_completadas:
                        actividadesCompletadas,

                    actividades: estadoActividades,

                    porcentaje_avance: porcentaje
                });
            }

            return res.json({
                id_estudiante: idEstudiante,
                unidades: progresoUnidades
            });

        } catch (error) {

            console.error(
                "Error al consultar progreso:",
                error.message
            );

            return res.status(
                error.estado || 500
            ).json({
                mensaje: error.estado
                    ? error.message
                    : "Error al consultar el progreso"
            });
        }
    }
);

module.exports = router;
