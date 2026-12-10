package com.example.mpaz_pro_6.network

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.PATCH
import retrofit2.http.DELETE

data class ContenidoAcademico(
    @SerializedName("id_contenido")
    val idContenido: Int,

    val titulo: String,
    val explicacion: String,
    val ejemplo: String?,

    @SerializedName("idea_clave")
    val ideaClave: String?,

    val asignatura: String,

    @SerializedName("id_unidad")
    val idUnidad: Int,

    val unidad: String,
    val objetivo: String,
    val estado: String
)

// Respuesta del microservicio Académico
data class ContenidosResponse(
    val mensaje: String,
    val contenidos: List<ContenidoAcademico>
)

data class OpcionUnidad(
    @SerializedName("id_unidad")
    val idUnidad: Int,
    val unidad: String,

    @SerializedName("id_oa")
    val idOa: Int,

    val objetivo: String,
    val asignatura: String
)

data class OpcionesUnidadResponse(
    val opciones: List<OpcionUnidad>
)

data class CrearContenidoRequest(
    @SerializedName("id_unidad")
    val idUnidad: Int,

    @SerializedName("id_oa")
    val idOa: Int,

    val titulo: String,
    val explicacion: String
)

data class CrearContenidoResponse(
    val mensaje: String,
    val contenido: ContenidoCreado
)

data class ContenidoCreado(
    val id: Int,
    val titulo: String,
    val estado: String
)

data class EnviarRevisionResponse(
    val mensaje: String
)

data class DocenteUtpApi(
    @SerializedName("id_docente") val idDocente: Int,
    val nombre: String,
    val asignatura: String?,
    val pendientes: Int,
    val autorizadas: Int,
    val borradores: Int,
    val rechazadas: Int
)
data class DocentesUtpResponse(val docentes: List<DocenteUtpApi>)
data class UnidadesDocenteUtpResponse(val unidades: List<UnidadPendienteApi>)

data class UnidadPendienteApi(
    @SerializedName("id_docente") val idDocente: Int,
    @SerializedName("id_unidad")
    val idUnidad: Int,
    val titulo: String,
    val version: Int,
    val estado: String,
    val asignatura: String
)

data class PendientesUtpResponse(
    val unidades: List<UnidadPendienteApi>
)

data class UnidadRevisionApi(
    @SerializedName("id_unidad")
    val idUnidad: Int,
    val titulo: String,
    val estado: String,
    val version: Int
)

data class ContenidoRevisionApi(
    @SerializedName("id_contenido")
    val idContenido: Int,
    val titulo: String,
    val explicacion: String,
    val estado: String,

    @SerializedName("id_docente")
    val idDocente: Int
)

data class DetalleRevisionResponse(
    val unidad: UnidadRevisionApi,
    val contenidos: List<ContenidoRevisionApi>
)

data class DecisionUtpRequest(
    val resultado: String,
    val observacion: String
)

data class DecisionUtpResponse(
    val mensaje: String,
    val estado: String,

    @SerializedName("id_revision")
    val idRevision: Int
)

data class AsignaturaCatalogo(
    @SerializedName("id_asignatura")
    val idAsignatura: Int,
    val nombre: String
)

data class ObjetivoCatalogo(
    @SerializedName("id_oa")
    val idOa: Int,

    @SerializedName("id_asignatura")
    val idAsignatura: Int,

    @SerializedName("codigo_oficial")
    val codigoOficial: String,

    val descripcion: String?
)

data class CatalogosResponse(
    val asignaturas: List<AsignaturaCatalogo>,
    val objetivos: List<ObjetivoCatalogo>
)

data class CrearUnidadRequest(
    @SerializedName("id_asignatura")
    val idAsignatura: Int,

    @SerializedName("id_oa")
    val idOa: Int,

    val titulo: String,
    val descripcion: String
)

data class UnidadCreadaResponse(
    @SerializedName("id_unidad")
    val idUnidad: Int,
    val titulo: String,
    val estado: String,
    val version: Int
)

data class CrearUnidadResponse(
    val mensaje: String,
    val unidad: UnidadCreadaResponse
)

// Gestión definitiva de unidades y edición de contenidos.
data class UnidadPropiaApi(
    @SerializedName("id_unidad") val idUnidad: Int,
    val titulo: String,
    val estado: String,
    val version: Int,
    val asignatura: String,
    val observacion: String?,
    @SerializedName("resultado_ultima_revision") val resultadoUltimaRevision: String?,
    @SerializedName("total_contenidos") val totalContenidos: Int
)

data class MisUnidadesResponse(val unidades: List<UnidadPropiaApi>)

data class IniciarCorreccionResponse(
    val mensaje: String,
    val estado: String,
    val version: Int
)

data class ContenidoEditableApi(
    @SerializedName("id_contenido") val idContenido: Int,
    val titulo: String,
    val explicacion: String,
    val estado: String
)

data class ContenidosUnidadResponse(val contenidos: List<ContenidoEditableApi>)

data class EditarContenidoRequest(val titulo: String, val explicacion: String)

data class EditarContenidoResponse(
    val mensaje: String,
    val contenido: ContenidoEditableApi
)

data class EstudianteAsignableApi(
    @SerializedName("id_estudiante")
    val idEstudiante: Int,

    val nombre: String,

    @SerializedName("curso_ficticio")
    val cursoFicticio: String?
)

data class EstudiantesAsignablesResponse(
    val estudiantes: List<EstudianteAsignableApi>
)

data class AsignadosResponse(
    @SerializedName("id_unidad")
    val idUnidad: Int,

    val asignados: List<Int>
)

data class AsignarUnidadRequest(
    @SerializedName("id_estudiante")
    val idEstudiante: Int
)

data class MensajeAcademicoResponse(
    val mensaje: String
)

// Endpoints del microservicio Académico
interface AcademicoApi {
    @GET("utp/docentes/{id}/unidades")
    suspend fun obtenerUnidadesDocenteUtp(@Header("Authorization") token: String, @Path("id") id: Int): UnidadesDocenteUtpResponse

    @GET("unidades/asignaturas-estudiante")
    suspend fun obtenerAsignaturasEstudiante(@Header("Authorization") token: String): CatalogosResponse

    @GET("utp/docentes")
    suspend fun obtenerDocentesUtp(@Header("Authorization") token: String): DocentesUtpResponse


    @GET("unidades/mis")
    suspend fun obtenerMisUnidades(
        @Header("Authorization") autorizacion: String
    ): MisUnidadesResponse

    @POST("unidades/{id}/iniciar-correccion")
    suspend fun iniciarCorreccion(
        @Header("Authorization") autorizacion: String,
        @Path("id") idUnidad: Int
    ): IniciarCorreccionResponse

    @GET("contenidos/unidad/{id}")
    suspend fun obtenerContenidosDeUnidad(
        @Header("Authorization") autorizacion: String,
        @Path("id") idUnidad: Int
    ): ContenidosUnidadResponse

    @PATCH("contenidos/{id}")
    suspend fun editarContenido(
        @Header("Authorization") autorizacion: String,
        @Path("id") idContenido: Int,
        @Body contenido: EditarContenidoRequest
    ): EditarContenidoResponse


    @GET("estudiante/contenidos")
    suspend fun obtenerContenidosAutorizados(
        @Header("Authorization") autorizacion: String
    ): ContenidosResponse

    @GET("contenidos/opciones")
    suspend fun obtenerOpcionesDocente(
        @Header("Authorization") autorizacion: String
    ): OpcionesUnidadResponse

    @POST("contenidos")
    suspend fun crearContenido(
        @Header("Authorization") autorizacion: String,
        @Body contenido: CrearContenidoRequest
    ): CrearContenidoResponse

    @POST("unidades/{id}/enviar-revision")
    suspend fun enviarUnidadRevision(
        @Header("Authorization") autorizacion: String,
        @Path("id") idUnidad: Int
    ): EnviarRevisionResponse

    @GET("utp/pendientes")
    suspend fun obtenerPendientesUtp(
        @Header("Authorization") autorizacion: String
    ): PendientesUtpResponse

    @GET("utp/unidades/{id}")
    suspend fun obtenerDetalleUtp(
        @Header("Authorization") autorizacion: String,
        @Path("id") idUnidad: Int
    ): DetalleRevisionResponse

    @POST("utp/unidades/{id}/decision")
    suspend fun registrarDecisionUtp(
        @Header("Authorization") autorizacion: String,
        @Path("id") idUnidad: Int,
        @Body decision: DecisionUtpRequest
    ): DecisionUtpResponse

    // Consultar asignaturas y objetivos de aprendizaje
    @GET("unidades/catalogos")
    suspend fun obtenerCatalogos(
        @Header("Authorization") autorizacion: String
    ): CatalogosResponse

    // Crear una unidad académica
    @POST("unidades")
    suspend fun crearUnidad(
        @Header("Authorization") autorizacion: String,
        @Body unidad: CrearUnidadRequest
    ): CrearUnidadResponse

    @GET("asignaciones/estudiantes")
    suspend fun obtenerEstudiantesAsignables(
        @Header("Authorization") autorizacion: String
    ): EstudiantesAsignablesResponse

    @GET("asignaciones/unidades/{id}")
    suspend fun obtenerAsignados(
        @Header("Authorization") autorizacion: String,
        @Path("id") idUnidad: Int
    ): AsignadosResponse

    @POST("asignaciones/unidades/{id}")
    suspend fun asignarUnidad(
        @Header("Authorization") autorizacion: String,
        @Path("id") idUnidad: Int,
        @Body solicitud: AsignarUnidadRequest
    ): MensajeAcademicoResponse

    @DELETE("asignaciones/unidades/{id}/estudiantes/{estudiante}")
    suspend fun quitarAsignacion(
        @Header("Authorization") autorizacion: String,
        @Path("id") idUnidad: Int,
        @Path("estudiante") idEstudiante: Int
    ): MensajeAcademicoResponse

    @GET("actividades/opciones")
    suspend fun obtenerOpcionesActividades(
        @Header("Authorization") autorizacion: String
    ): OpcionesActividadesResponse

    @GET("actividades/mis")
    suspend fun obtenerMisActividades(
        @Header("Authorization") autorizacion: String
    ): ActividadesAcademicasResponse

    @POST("actividades")
    suspend fun crearActividad(
        @Header("Authorization") autorizacion: String,
        @Body solicitud: CrearActividadAcademicaRequest
    ): RespuestaActividadApi

    @DELETE("actividades/{id}")
    suspend fun eliminarActividad(
        @Header("Authorization") autorizacion: String,
        @Path("id") idActividad: Int
    ): RespuestaActividadApi

    @GET("actividades/utp/unidad/{id}")
    suspend fun obtenerActividadesUtp(
        @Header("Authorization") autorizacion: String,
        @Path("id") idUnidad: Int
    ): ActividadesAcademicasResponse

    @GET("actividades/estudiante")
    suspend fun obtenerActividadesEstudiante(
        @Header("Authorization") autorizacion: String
    ): ActividadesAcademicasResponse
}