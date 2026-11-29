
const express = require("express");
const db = require("./database");

const {
    autenticar,
    autorizar
} = require("./authMiddleware");

const {
    obtenerUnidadesDocente,
    obtenerEstudiantesAsignados,
    obtenerActividadesDocente
} = require("./academicoClient");

const router = express.Router();

const USUARIOS_URL =
    (process.env.USUARIOS_URL ||
        "http://127.0.0.1:3001").replace(/\/+$/, "");

function crearError(estado, mensaje) {

    const error = new Error(mensaje);
    error.estado = estado;

    return error;
}

function idValido(valor) {
    return Number.isSafeInteger(valor) && valor > 0;
}

// Consultar estudiantes activos
async function obtenerEstudiantes(autorizacion) {

    let respuesta;

    try {

        respuesta = await fetch(
            `${USUARIOS_URL}/auth/estudiantes`,
            {
                headers: {
                    Authorization: autorizacion
                },
                signal: AbortSignal.timeout(5000)
            }
        );

    } catch (error) {

        throw crearError(
            503,
            "Microservicio de Usuarios no disponible"
        );
    }

    if (!respuesta.ok) {

        throw crearError(
            respuesta.status >= 500
                ? 503
                : respuesta.status,

            "No se pudo consultar estudiantes"
        );
    }

    const datos = await respuesta.json();

    if (!Array.isArray(datos.estudiantes)) {

        throw crearError(
            502,
            "Respuesta de estudiantes invalida"
        );
    }

    return datos.estudiantes;
}

// Cargar informacion necesaria para los informes
async function cargarContexto(autorizacion) {

    const [
        unidades,
        actividades,
        estudiantes
    ] = await Promise.all([

        obtenerUnidadesDocente(autorizacion),

        obtenerActividadesDocente(autorizacion),

        obtenerEstudiantes(autorizacion)
    ]);

    return {
        unidades,
        actividades,
        estudiantes
    };
}

// Obtener el ultimo intento de cada actividad
function obtenerUltimoIntento(
    idProgreso,
    idActividad
) {

    return db.prepare(`
        SELECT *
        FROM INTENTO_ACTIVIDAD
        WHERE id_progreso = ?
          AND id_actividad = ?
        ORDER BY numero_intento DESC
        LIMIT 1
    `).get(
        idProgreso,
        idActividad
    );
}

// Construir informe utilizando resultados reales
function construirInforme(
    unidad,
    estudiante,
    actividades,
    idDocente
) {

    const progreso = db.prepare(`
        SELECT id_progreso
        FROM PROGRESO_UNIDAD
        WHERE id_estudiante = ?
          AND id_unidad = ?
    `).get(
        estudiante.id_estudiante,
        unidad.id_unidad
    );

    if (!progreso) {
        return null;
    }

    const actividadesUnidad = actividades.filter(
        a => a.id_unidad === unidad.id_unidad
    );

    const resultados = [];

    const objetivos = new Map();

    let totalPreguntas = 0;
    let totalCorrectas = 0;
    let ultimaFecha = null;

    for (const actividad of actividadesUnidad) {

        const intento = obtenerUltimoIntento(
            progreso.id_progreso,
            actividad.id_actividad
        );

        if (!intento) {
            continue;
        }

        const respuestas = db.prepare(`
            SELECT
                id_pregunta,
                es_correcta
            FROM RESPUESTA
            WHERE id_intento = ?
        `).all(intento.id_intento);

        const preguntas = new Map(
            actividad.preguntas.map(
                p => [p.id_pregunta, p]
            )
        );

        // Evitar mezclar preguntas antiguas
        // con preguntas actualmente disponibles.
        if (
            respuestas.length !== intento.total_preguntas ||
            respuestas.some(
                r => !preguntas.has(r.id_pregunta)
            )
        ) {
            continue;
        }

        resultados.push({

            id_actividad:
                actividad.id_actividad,

            titulo:
                actividad.titulo,

            numero_intento:
                intento.numero_intento,

            total_preguntas:
                intento.total_preguntas,

            respuestas_correctas:
                intento.respuestas_correctas,

            porcentaje:
                intento.porcentaje
        });

        if (
            !ultimaFecha ||
            intento.fecha_intento > ultimaFecha
        ) {
            ultimaFecha = intento.fecha_intento;
        }

        for (const respuesta of respuestas) {

            const pregunta = preguntas.get(
                respuesta.id_pregunta
            );

            const idOA = pregunta.id_oa;

            if (!objetivos.has(idOA)) {

                objetivos.set(idOA, {
                    id_oa: idOA,
                    objetivo: pregunta.objetivo,
                    total_preguntas: 0,
                    respuestas_correctas: 0
                });
            }

            const objetivo = objetivos.get(idOA);

            objetivo.total_preguntas++;
            totalPreguntas++;

            if (respuesta.es_correcta === 1) {

                objetivo.respuestas_correctas++;
                totalCorrectas++;
            }
        }
    }

    // No generar informes sin evaluaciones realizadas
    if (totalPreguntas === 0) {
        return null;
    }

    const resultadosOA = Array.from(
        objetivos.values()
    ).map(objetivo => ({

        ...objetivo,

        porcentaje: Math.round(
            objetivo.respuestas_correctas *
            100 / objetivo.total_preguntas
        )
    })).sort(
        (a, b) => a.id_oa - b.id_oa
    );

    const rendimiento = Math.round(
        totalCorrectas * 100 / totalPreguntas
    );

    // Identificar fortalezas y aspectos por reforzar
    const fortalezas = resultadosOA
        .filter(oa => oa.porcentaje >= 70)
        .map(oa =>
            `${oa.objetivo}: ${oa.porcentaje}% de logro`
        );

    const aspectosRefuerzo = resultadosOA
        .filter(oa => oa.porcentaje < 70)
        .map(oa =>
            `${oa.objetivo}: requiere reforzamiento (${oa.porcentaje}%)`
        );

    const informeGuardado = db.prepare(`
        SELECT *
        FROM INFORME_PEDAGOGICO
        WHERE id_progreso = ?
    `).get(progreso.id_progreso);

    // Comprobar que la validacion corresponda
    // a los resultados actuales.
    const validado =

        informeGuardado?.estado === "VALIDADO" &&

        informeGuardado.id_docente === idDocente &&

        informeGuardado.rendimiento === rendimiento &&

        informeGuardado.fortalezas ===
            JSON.stringify(fortalezas) &&

        informeGuardado.aspectos_refuerzo ===
            JSON.stringify(aspectosRefuerzo);

    return {

        id_informe:
            informeGuardado?.id_informe || null,

        id_progreso:
            progreso.id_progreso,

        id_estudiante:
            estudiante.id_estudiante,

        estudiante:
            estudiante.nombre,

        curso:
            estudiante.curso_ficticio,

        id_unidad:
            unidad.id_unidad,

        unidad:
            unidad.titulo,

        asignatura:
            unidad.asignatura,

        rendimiento,

        total_preguntas:
            totalPreguntas,

        respuestas_correctas:
            totalCorrectas,

        total_actividades:
            actividadesUnidad.length,

        actividades_realizadas:
            resultados.length,

        actividades:
            resultados,

        objetivos:
            resultadosOA,

        fortalezas,

        aspectos_refuerzo:
            aspectosRefuerzo,

        estado: validado
            ? "VALIDADO"
            : "PENDIENTE",

        fecha_generacion:
            ultimaFecha,

        fecha_validacion: validado
            ? informeGuardado.fecha_validacion
            : null
    };
}

// Comprobar que el docente tenga acceso al informe
async function obtenerContextoInforme(
    req
) {

    const idUnidad = Number(req.params.idUnidad);

    const idEstudiante = Number(
        req.params.idEstudiante
    );

    if (
        !idValido(idUnidad) ||
        !idValido(idEstudiante)
    ) {

        throw crearError(
            400,
            "Identificadores invalidos"
        );
    }

    const autorizacion = req.headers.authorization;

    const contexto = await cargarContexto(
        autorizacion
    );

    const unidad = contexto.unidades.find(
        u => u.id_unidad === idUnidad
    );

    if (!unidad) {

        throw crearError(
            403,
            "No tienes acceso a esta unidad"
        );
    }

    const asignados =
        await obtenerEstudiantesAsignados(
            idUnidad,
            autorizacion
        );

    if (!asignados.includes(idEstudiante)) {

        throw crearError(
            403,
            "El estudiante no pertenece a esta unidad"
        );
    }

    const estudiante = contexto.estudiantes.find(
        e => e.id_estudiante === idEstudiante
    );

    if (!estudiante) {

        throw crearError(
            404,
            "Estudiante no encontrado"
        );
    }

    return {
        unidad,
        estudiante,
        actividades: contexto.actividades,
        idDocente: req.usuario.id
    };
}

function responderError(res, error) {

    console.error(
        "Error en informes:",
        error.message
    );

    return res.status(
        error.estado || 500
    ).json({

        mensaje: error.estado
            ? error.message
            : "Error al procesar el informe"
    });
}

// Listar informes disponibles del docente
router.get(
    "/mis",
    autenticar,
    autorizar("Docente"),
    async (req, res) => {

        try {

            const autorizacion =
                req.headers.authorization;

            const contexto =
                await cargarContexto(autorizacion);

            const informes = [];

            for (const unidad of contexto.unidades) {

                const asignados =
                    await obtenerEstudiantesAsignados(
                        unidad.id_unidad,
                        autorizacion
                    );

                for (const idEstudiante of asignados) {

                    const estudiante =
                        contexto.estudiantes.find(
                            e => e.id_estudiante ===
                                idEstudiante
                        );

                    if (!estudiante) {
                        continue;
                    }

                    const informe = construirInforme(
                        unidad,
                        estudiante,
                        contexto.actividades,
                        req.usuario.id
                    );

                    if (informe) {
                        informes.push(informe);
                    }
                }
            }

            return res.json({

                total: informes.length,

                pendientes: informes.filter(
                    i => i.estado === "PENDIENTE"
                ).length,

                validados: informes.filter(
                    i => i.estado === "VALIDADO"
                ).length,

                informes
            });

        } catch (error) {

            return responderError(res, error);
        }
    }
);

// Consultar un informe especifico
router.get(
    "/unidades/:idUnidad/estudiantes/:idEstudiante",
    autenticar,
    autorizar("Docente"),
    async (req, res) => {

        try {

            const contexto =
                await obtenerContextoInforme(req);

            const informe = construirInforme(
                contexto.unidad,
                contexto.estudiante,
                contexto.actividades,
                contexto.idDocente
            );

            if (!informe) {

                return res.status(404).json({
                    mensaje: "Todavia no existen resultados"
                });
            }

            return res.json({ informe });

        } catch (error) {

            return responderError(res, error);
        }
    }
);

// Validar manualmente un informe pedagogico
router.post(
    "/unidades/:idUnidad/estudiantes/:idEstudiante/validar",
    autenticar,
    autorizar("Docente"),
    async (req, res) => {

        try {

            const contexto =
                await obtenerContextoInforme(req);

            const validar = db.transaction(() => {

                const informe = construirInforme(
                    contexto.unidad,
                    contexto.estudiante,
                    contexto.actividades,
                    contexto.idDocente
                );

                if (!informe) {

                    throw crearError(
                        404,
                        "No existen resultados para validar"
                    );
                }

                if (informe.estado === "VALIDADO") {
                    return informe;
                }

                db.prepare(`
                    INSERT INTO INFORME_PEDAGOGICO (
                        id_progreso,
                        id_docente,
                        rendimiento,
                        fortalezas,
                        aspectos_refuerzo,
                        estado,
                        fecha_generacion,
                        fecha_validacion
                    )
                    VALUES (
                        ?, ?, ?, ?, ?,
                        'VALIDADO',
                        CURRENT_TIMESTAMP,
                        CURRENT_TIMESTAMP
                    )

                    ON CONFLICT(id_progreso)
                    DO UPDATE SET

                        id_docente =
                            excluded.id_docente,

                        rendimiento =
                            excluded.rendimiento,

                        fortalezas =
                            excluded.fortalezas,

                        aspectos_refuerzo =
                            excluded.aspectos_refuerzo,

                        estado = 'VALIDADO',

                        fecha_generacion =
                            CURRENT_TIMESTAMP,

                        fecha_validacion =
                            CURRENT_TIMESTAMP
                `).run(

                    informe.id_progreso,

                    contexto.idDocente,

                    informe.rendimiento,

                    JSON.stringify(
                        informe.fortalezas
                    ),

                    JSON.stringify(
                        informe.aspectos_refuerzo
                    )
                );

                return construirInforme(
                    contexto.unidad,
                    contexto.estudiante,
                    contexto.actividades,
                    contexto.idDocente
                );
            });

            const informe = validar.immediate();

            return res.json({

                mensaje: "Informe validado correctamente",

                informe
            });

        } catch (error) {

            return responderError(res, error);
        }
    }
);

module.exports = router;
