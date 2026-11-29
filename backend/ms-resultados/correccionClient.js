
const ACADEMICO_URL =
    (process.env.ACADEMICO_URL ||
        "http://127.0.0.1:3002").replace(/\/+$/, "");

function crearError(estado, mensaje) {

    const error = new Error(mensaje);

    error.estado = estado;

    return error;
}

// Solicitar al microservicio Academico
// la correccion de las respuestas
async function corregirActividad(
    idActividad,
    respuestas,
    autorizacion
) {

    const claveInterna =
        process.env.INTERNAL_API_KEY;

    if (!claveInterna || claveInterna.length < 32) {

        throw crearError(
            503,
            "Comunicacion interna no configurada"
        );
    }

    let respuesta;

    try {

        respuesta = await fetch(
            `${ACADEMICO_URL}/interno/actividades/${idActividad}/corregir`,
            {
                method: "POST",

                headers: {
                    Authorization: autorizacion,
                    "Content-Type": "application/json",
                    "x-internal-key": claveInterna
                },

                body: JSON.stringify({
                    respuestas
                }),

                signal: AbortSignal.timeout(5000)
            }
        );

    } catch (error) {

        throw crearError(
            503,
            "Microservicio Academico no disponible"
        );
    }

    let datos;

    try {

        datos = await respuesta.json();

    } catch (error) {

        throw crearError(
            502,
            "Respuesta de correccion invalida"
        );
    }

    if (!respuesta.ok) {

        throw crearError(
            respuesta.status >= 500
                ? 503
                : respuesta.status,

            datos.mensaje ||
                "No se pudo corregir la actividad"
        );
    }

    if (
        datos.id_actividad !== idActividad ||
        !Number.isSafeInteger(datos.id_unidad) ||
        !Number.isSafeInteger(datos.max_intentos) ||
        datos.max_intentos < 1 ||
        !Number.isSafeInteger(datos.total_preguntas) ||
        datos.total_preguntas < 1 ||
        !Number.isSafeInteger(datos.respuestas_correctas) ||
        datos.respuestas_correctas < 0 ||
        datos.respuestas_correctas > datos.total_preguntas ||
        !Number.isFinite(datos.porcentaje) ||
        datos.porcentaje < 0 ||
        datos.porcentaje > 100 ||
        !Array.isArray(datos.respuestas) ||
        datos.respuestas.length !== datos.total_preguntas
    ) {

        throw crearError(
            502,
            "Resultado de correccion invalido"
        );
    }

    return datos;
}

module.exports = {
    corregirActividad
};
