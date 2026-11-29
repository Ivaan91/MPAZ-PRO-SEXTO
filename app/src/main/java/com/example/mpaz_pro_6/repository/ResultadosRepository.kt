
package com.example.mpaz_pro_6.repository

import com.example.mpaz_pro_6.network.*

class ResultadosRepository(
    private val api: ResultadosApi =
        RetrofitClient.resultadosApi
) {

    // Obtener el token de la sesion actual
    private fun autorizacion(): String {

        val token = SesionActual.token

        check(!token.isNullOrBlank()) {
            "No existe una sesion activa"
        }

        return "Bearer $token"
    }

    // Registrar contenido completado
    suspend fun completarContenido(
        idContenido: Int
    ): ContenidoCompletadoResponse {

        return api.completarContenido(
            autorizacion(),
            idContenido
        )
    }

    // Consultar progreso del estudiante
    suspend fun obtenerMiProgreso():
            ProgresoEstudianteResponse {

        return api.obtenerMiProgreso(
            autorizacion()
        )
    }

    // Consultar intentos de una actividad
    suspend fun obtenerIntentos(
        idActividad: Int
    ): HistorialIntentosResponse {

        return api.obtenerIntentos(
            autorizacion(),
            idActividad
        )
    }

    // Registrar respuestas de una actividad
    suspend fun registrarIntento(
        idActividad: Int,
        respuestas: List<RespuestaEstudianteApi>
    ): ResultadoIntentoResponse {

        return api.registrarIntento(
            autorizacion(),
            idActividad,
            RegistrarIntentoRequest(
                respuestas = respuestas
            )
        )
    }

    // Consultar informes del docente
    suspend fun obtenerMisInformes():
            InformesDocenteResponse {

        return api.obtenerMisInformes(
            autorizacion()
        )
    }

    // Consultar un informe especifico
    suspend fun obtenerInforme(
        idUnidad: Int,
        idEstudiante: Int
    ): InformePedagogicoApi {

        return api.obtenerInforme(
            autorizacion(),
            idUnidad,
            idEstudiante
        ).informe
    }

    // Validar informe pedagogico
    suspend fun validarInforme(
        idUnidad: Int,
        idEstudiante: Int
    ): InformePedagogicoApi {

        return api.validarInforme(
            autorizacion(),
            idUnidad,
            idEstudiante
        ).informe
    }
}
