package com.example.mpaz_pro_6.network

import com.google.gson.annotations.SerializedName

data class OpcionActividadApi(
    @SerializedName("id_unidad") val idUnidad: Int,
    val unidad: String,
    @SerializedName("id_oa") val idOa: Int,
    val objetivo: String,
    val asignatura: String
)

data class OpcionesActividadesResponse(
    val opciones: List<OpcionActividadApi>
)

data class PreguntaNuevaApi(
    @SerializedName("id_oa") val idOa: Int,
    val enunciado: String,
    val dificultad: String,
    val alternativas: List<String>,
    val correcta: Int
)

data class CrearActividadAcademicaRequest(
    @SerializedName("id_unidad") val idUnidad: Int,
    val titulo: String,
    val instrucciones: String,
    @SerializedName("max_intentos") val maxIntentos: Int,
    val preguntas: List<PreguntaNuevaApi>
)

data class RespuestaActividadApi(
    val mensaje: String,
    @SerializedName("id_actividad") val idActividad: Int? = null
)

data class AlternativaAcademicaApi(
    @SerializedName("id_alternativa") val idAlternativa: Int,
    val texto: String,
    val orden: Int,
    @SerializedName("es_correcta") val esCorrecta: Int? = null
)

data class PreguntaAcademicaApi(
    @SerializedName("id_pregunta") val idPregunta: Int,
    val enunciado: String,
    val dificultad: String,
    val objetivo: String,
    val alternativas: List<AlternativaAcademicaApi>
)

data class ActividadAcademicaApi(
    @SerializedName("id_actividad") val idActividad: Int,
    @SerializedName("id_unidad") val idUnidad: Int,
    val titulo: String,
    val instrucciones: String,
    @SerializedName("max_intentos") val maxIntentos: Int,
    val unidad: String,
    @SerializedName("estado_unidad") val estadoUnidad: String,
    val asignatura: String,
    val preguntas: List<PreguntaAcademicaApi>
)

data class ActividadesAcademicasResponse(
    val actividades: List<ActividadAcademicaApi>
)