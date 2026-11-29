
package com.example.mpaz_pro_6.network

import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

data class ContenidoCompletadoResponse(

    val mensaje: String,

    @SerializedName("id_progreso")
    val idProgreso: Int,

    @SerializedName("id_unidad")
    val idUnidad: Int,

    @SerializedName("id_contenido")
    val idContenido: Int,

    val completado: Boolean
)

data class ProgresoActividadApi(

    @SerializedName("id_actividad")
    val idActividad: Int,

    @SerializedName("intentos_realizados")
    val intentosRealizados: Int,

    @SerializedName("max_intentos")
    val maxIntentos: Int,

    @SerializedName("intentos_restantes")
    val intentosRestantes: Int,

    val completada: Boolean
)

data class ProgresoUnidadApi(

    @SerializedName("id_unidad")
    val idUnidad: Int,

    val unidad: String,

    val asignatura: String,

    @SerializedName("total_contenidos")
    val totalContenidos: Int,

    @SerializedName("contenidos_completados")
    val contenidosCompletados: List<Int>,

    @SerializedName("total_actividades")
    val totalActividades: Int,

    @SerializedName("actividades_completadas")
    val actividadesCompletadas: Int,

    val actividades: List<ProgresoActividadApi>,

    @SerializedName("porcentaje_avance")
    val porcentajeAvance: Int
)

data class ProgresoEstudianteResponse(

    @SerializedName("id_estudiante")
    val idEstudiante: Int,

    val unidades: List<ProgresoUnidadApi>
)

// ==========================================
// MODELOS DE INTENTOS Y RESPUESTAS
// ==========================================

data class RespuestaEstudianteApi(

    @SerializedName("id_pregunta")
    val idPregunta: Int,

    @SerializedName("id_alternativa")
    val idAlternativa: Int
)

data class RegistrarIntentoRequest(

    val respuestas: List<RespuestaEstudianteApi>
)

data class RespuestaCorregidaApi(

    @SerializedName("id_pregunta")
    val idPregunta: Int,

    @SerializedName("id_alternativa")
    val idAlternativa: Int,

    @SerializedName("es_correcta")
    val esCorrecta: Boolean
)

data class IntentoHistorialApi(

    @SerializedName("id_intento")
    val idIntento: Int,

    @SerializedName("numero_intento")
    val numeroIntento: Int,

    @SerializedName("total_preguntas")
    val totalPreguntas: Int,

    @SerializedName("respuestas_correctas")
    val respuestasCorrectas: Int,

    val porcentaje: Double,

    @SerializedName("fecha_intento")
    val fechaIntento: String
)

data class HistorialIntentosResponse(

    @SerializedName("id_actividad")
    val idActividad: Int,

    @SerializedName("max_intentos")
    val maxIntentos: Int,

    @SerializedName("intentos_realizados")
    val intentosRealizados: Int,

    @SerializedName("intentos_restantes")
    val intentosRestantes: Int,

    val intentos: List<IntentoHistorialApi>
)

data class ResultadoIntentoResponse(

    val mensaje: String,

    @SerializedName("id_intento")
    val idIntento: Int,

    @SerializedName("id_actividad")
    val idActividad: Int,

    @SerializedName("id_unidad")
    val idUnidad: Int,

    @SerializedName("numero_intento")
    val numeroIntento: Int,

    @SerializedName("total_preguntas")
    val totalPreguntas: Int,

    @SerializedName("respuestas_correctas")
    val respuestasCorrectas: Int,

    val porcentaje: Double,

    @SerializedName("max_intentos")
    val maxIntentos: Int,

    @SerializedName("intentos_restantes")
    val intentosRestantes: Int,

    val respuestas: List<RespuestaCorregidaApi>
)

// ==========================================
// MODELOS DE INFORMES PEDAGOGICOS
// ==========================================

data class ResultadoActividadInformeApi(

    @SerializedName("id_actividad")
    val idActividad: Int,

    val titulo: String,

    @SerializedName("numero_intento")
    val numeroIntento: Int,

    @SerializedName("total_preguntas")
    val totalPreguntas: Int,

    @SerializedName("respuestas_correctas")
    val respuestasCorrectas: Int,

    val porcentaje: Double
)

data class ResultadoOaApi(

    @SerializedName("id_oa")
    val idOa: Int,

    val objetivo: String,

    @SerializedName("total_preguntas")
    val totalPreguntas: Int,

    @SerializedName("respuestas_correctas")
    val respuestasCorrectas: Int,

    val porcentaje: Double
)

data class InformePedagogicoApi(

    @SerializedName("id_informe")
    val idInforme: Int?,

    @SerializedName("id_progreso")
    val idProgreso: Int,

    @SerializedName("id_estudiante")
    val idEstudiante: Int,

    val estudiante: String,

    val curso: String?,

    @SerializedName("id_unidad")
    val idUnidad: Int,

    val unidad: String,

    val asignatura: String,

    val rendimiento: Double,

    @SerializedName("total_preguntas")
    val totalPreguntas: Int,

    @SerializedName("respuestas_correctas")
    val respuestasCorrectas: Int,

    @SerializedName("total_actividades")
    val totalActividades: Int,

    @SerializedName("actividades_realizadas")
    val actividadesRealizadas: Int,

    val actividades: List<ResultadoActividadInformeApi>,

    val objetivos: List<ResultadoOaApi>,

    val fortalezas: List<String>,

    @SerializedName("aspectos_refuerzo")
    val aspectosRefuerzo: List<String>,

    val estado: String,

    @SerializedName("fecha_generacion")
    val fechaGeneracion: String?,

    @SerializedName("fecha_validacion")
    val fechaValidacion: String?
)

data class InformesDocenteResponse(

    val total: Int,

    val pendientes: Int,

    val validados: Int,

    val informes: List<InformePedagogicoApi>
)

data class DetalleInformeResponse(

    val informe: InformePedagogicoApi
)

data class ValidarInformeResponse(

    val mensaje: String,

    val informe: InformePedagogicoApi
)


interface ResultadosApi {

    // Registrar contenido completado
    @POST("progreso/contenidos/{id}/completar")
    suspend fun completarContenido(

        @Header("Authorization")
        autorizacion: String,

        @Path("id")
        idContenido: Int

    ): ContenidoCompletadoResponse

    // Consultar progreso del estudiante
    @GET("progreso/mis")
    suspend fun obtenerMiProgreso(

        @Header("Authorization")
        autorizacion: String

    ): ProgresoEstudianteResponse

    // Consultar intentos de una actividad
    @GET("intentos/actividades/{id}")
    suspend fun obtenerIntentos(

        @Header("Authorization")
        autorizacion: String,

        @Path("id")
        idActividad: Int

    ): HistorialIntentosResponse

    // Registrar un intento
    @POST("intentos/actividades/{id}")
    suspend fun registrarIntento(

        @Header("Authorization")
        autorizacion: String,

        @Path("id")
        idActividad: Int,

        @Body
        solicitud: RegistrarIntentoRequest

    ): ResultadoIntentoResponse

    // Consultar informes del docente
    @GET("informes/mis")
    suspend fun obtenerMisInformes(

        @Header("Authorization")
        autorizacion: String

    ): InformesDocenteResponse

    // Consultar un informe especifico
    @GET("informes/unidades/{idUnidad}/estudiantes/{idEstudiante}")
    suspend fun obtenerInforme(

        @Header("Authorization")
        autorizacion: String,

        @Path("idUnidad")
        idUnidad: Int,

        @Path("idEstudiante")
        idEstudiante: Int

    ): DetalleInformeResponse

    // Validar informe pedagogico
    @POST("informes/unidades/{idUnidad}/estudiantes/{idEstudiante}/validar")
    suspend fun validarInforme(

        @Header("Authorization")
        autorizacion: String,

        @Path("idUnidad")
        idUnidad: Int,

        @Path("idEstudiante")
        idEstudiante: Int

    ): ValidarInformeResponse
}
