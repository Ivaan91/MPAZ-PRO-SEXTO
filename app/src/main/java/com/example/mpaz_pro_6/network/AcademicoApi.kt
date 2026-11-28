package com.example.mpaz_pro_6.network

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

// Contenido recibido desde SQLite mediante Node.js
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

data class UnidadPendienteApi(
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

// Endpoints del microservicio Académico
interface AcademicoApi {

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

}
