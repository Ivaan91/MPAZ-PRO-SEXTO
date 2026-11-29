
const ACADEMICO_URL =
    (process.env.ACADEMICO_URL ||
        "http://127.0.0.1:3002").replace(/\/+$/, "");

// Crear errores con un codigo HTTP asociado
function crearError(estado, mensaje) {
    const error = new Error(mensaje);
    error.estado = estado;
    return error;
}

// Comprobar identificadores numericos
function idValido(valor) {
    return Number.isSafeInteger(valor) && valor > 0;
}

// Realizar solicitudes al microservicio Academico
async function consultarAcademico(ruta, autorizacion) {

    let respuesta;

    try {

        respuesta = await fetch(
            `${ACADEMICO_URL}${ruta}`,
            {
                method: "GET",
                headers: {
                    Authorization: autorizacion,
                    Accept: "application/json"
                },
                signal: AbortSignal.timeout(5000)
            }
        );

    } catch (error) {

        throw crearError(
            503,
            "Microservicio Academico no disponible"
        );
    }

    if (!respuesta.ok) {

        const estado = respuesta.status >= 500
            ? 503
            : respuesta.status;

        throw crearError(
            estado,
            "No se pudo consultar el servicio Academico"
        );
    }

    try {

        return await respuesta.json();

    } catch (error) {

        throw crearError(
            502,
            "Respuesta invalida del servicio Academico"
        );
    }
}

// Comprobar que la respuesta contiene una lista
function obtenerLista(datos, campo) {

    if (!Array.isArray(datos?.[campo])) {

        throw crearError(
            502,
            "Formato de respuesta academica invalido"
        );
    }

    return datos[campo];
}

// Obtener contenidos autorizados del estudiante
async function obtenerContenidosEstudiante(autorizacion) {

    const datos = await consultarAcademico(
        "/estudiante/contenidos",
        autorizacion
    );

    return obtenerLista(datos, "contenidos");
}

// Obtener actividades asignadas al estudiante
async function obtenerActividadesEstudiante(autorizacion) {

    const datos = await consultarAcademico(
        "/actividades/estudiante",
        autorizacion
    );

    return obtenerLista(datos, "actividades");
}

// Comprobar acceso a un contenido especifico
async function obtenerContenidoAutorizado(
    idContenido,
    autorizacion
) {

    if (!idValido(idContenido)) {

        throw crearError(
            400,
            "Identificador de contenido invalido"
        );
    }

    const contenidos =
        await obtenerContenidosEstudiante(autorizacion);

    const contenido = contenidos.find(
        elemento => elemento.id_contenido === idContenido
    );

    if (!contenido) {

        throw crearError(
            403,
            "No tienes acceso a este contenido"
        );
    }

    return contenido;
}

// Comprobar acceso a una actividad especifica
async function obtenerActividadAutorizada(
    idActividad,
    autorizacion
) {

    if (!idValido(idActividad)) {

        throw crearError(
            400,
            "Identificador de actividad invalido"
        );
    }

    const actividades =
        await obtenerActividadesEstudiante(autorizacion);

    const actividad = actividades.find(
        elemento => elemento.id_actividad === idActividad
    );

    if (!actividad) {

        throw crearError(
            403,
            "No tienes acceso a esta actividad"
        );
    }

    return actividad;
}

// Obtener las unidades pertenecientes al docente
async function obtenerUnidadesDocente(autorizacion) {

    const datos = await consultarAcademico(
        "/unidades/mis",
        autorizacion
    );

    return obtenerLista(datos, "unidades");
}

// Comprobar que una unidad pertenece al docente
async function obtenerUnidadDocente(
    idUnidad,
    autorizacion
) {

    if (!idValido(idUnidad)) {

        throw crearError(
            400,
            "Identificador de unidad invalido"
        );
    }

    const unidades =
        await obtenerUnidadesDocente(autorizacion);

    const unidad = unidades.find(
        elemento => elemento.id_unidad === idUnidad
    );

    if (!unidad) {

        throw crearError(
            403,
            "Esta unidad no pertenece al docente"
        );
    }

    return unidad;
}

// Obtener estudiantes asignados a una unidad
async function obtenerEstudiantesAsignados(
    idUnidad,
    autorizacion
) {

    await obtenerUnidadDocente(
        idUnidad,
        autorizacion
    );

    const datos = await consultarAcademico(
        `/asignaciones/unidades/${idUnidad}`,
        autorizacion
    );

    return obtenerLista(datos, "asignados");
}

// Obtener actividades pertenecientes al docente
async function obtenerActividadesDocente(autorizacion) {

    const datos = await consultarAcademico(
        "/actividades/mis",
        autorizacion
    );

    return obtenerLista(datos, "actividades");
}

module.exports = {
    obtenerContenidosEstudiante,
    obtenerActividadesEstudiante,
    obtenerContenidoAutorizado,
    obtenerActividadAutorizada,
    obtenerUnidadesDocente,
    obtenerUnidadDocente,
    obtenerEstudiantesAsignados,
    obtenerActividadesDocente
};
