
package com.example.mpaz_pro_6.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpaz_pro_6.network.*
import com.example.mpaz_pro_6.repository.ResultadosRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class ActividadesEstudianteUiState(

    val actividades: List<ActividadAcademicaApi> =
        emptyList(),

    val actividadSeleccionada: ActividadAcademicaApi? =
        null,

    val respuestas: Map<Int, Int> =
        emptyMap(),

    val historial: HistorialIntentosResponse? =
        null,

    val resultado: ResultadoIntentoResponse? =
        null,

    val cargando: Boolean = false,

    val cargandoHistorial: Boolean = false,

    val enviando: Boolean = false,

    val error: String? = null
)

class ActividadesEstudianteViewModel(
    private val repository: ResultadosRepository =
        ResultadosRepository()
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(
            ActividadesEstudianteUiState()
        )

    val uiState = _uiState.asStateFlow()

    // Consultar actividades autorizadas
    fun cargar() {

        val estado = _uiState.value

        if (
            estado.cargando ||
            estado.cargandoHistorial ||
            estado.enviando
        ) return

        _uiState.value =
            ActividadesEstudianteUiState(
                cargando = true
            )

        viewModelScope.launch {

            try {

                val token = SesionActual.token

                check(!token.isNullOrBlank()) {
                    "No existe una sesión activa."
                }

                val actividades =
                    RetrofitClient.academicoApi
                        .obtenerActividadesEstudiante(
                            "Bearer $token"
                        ).actividades

                _uiState.value =
                    _uiState.value.copy(
                        actividades = actividades
                    )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                _uiState.value =
                    _uiState.value.copy(
                        error = mensajeError(e)
                    )

            } finally {

                _uiState.value =
                    _uiState.value.copy(
                        cargando = false
                    )
            }
        }
    }

    // Seleccionar actividad y consultar intentos reales
    fun abrirActividad(idActividad: Int) {

        val estado = _uiState.value

        if (
            estado.cargando ||
            estado.cargandoHistorial ||
            estado.enviando
        ) return

        val actividad = estado.actividades.find {
            it.idActividad == idActividad
        } ?: return

        _uiState.value = estado.copy(

            actividadSeleccionada = actividad,

            respuestas = emptyMap(),

            resultado = null,

            historial = null,

            cargandoHistorial = true,

            error = null
        )

        viewModelScope.launch {

            try {

                val historial =
                    repository.obtenerIntentos(
                        idActividad
                    )

                _uiState.value =
                    _uiState.value.copy(
                        historial = historial
                    )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                _uiState.value =
                    _uiState.value.copy(
                        error = mensajeError(e)
                    )

            } finally {

                _uiState.value =
                    _uiState.value.copy(
                        cargandoHistorial = false
                    )
            }
        }
    }

    // Seleccionar una alternativa
    fun seleccionarRespuesta(
        idPregunta: Int,
        idAlternativa: Int
    ) {

        val estado = _uiState.value

        if (
            estado.enviando ||
            estado.cargandoHistorial ||
            estado.resultado != null ||
            (estado.historial?.intentosRestantes ?: 0) <= 0
        ) return

        val pregunta =
            estado.actividadSeleccionada
                ?.preguntas
                ?.find {
                    it.idPregunta == idPregunta
                } ?: return

        if (
            pregunta.alternativas.none {
                it.idAlternativa == idAlternativa
            }
        ) return

        _uiState.value = estado.copy(

            respuestas = estado.respuestas +
                    (idPregunta to idAlternativa)
        )
    }

    // Enviar respuestas al backend
    fun enviarRespuestas() {

        val estado = _uiState.value

        val actividad =
            estado.actividadSeleccionada ?: return

        if (
            estado.enviando ||
            estado.cargandoHistorial ||
            estado.resultado != null ||
            (estado.historial?.intentosRestantes ?: 0) <= 0 ||
            actividad.preguntas.isEmpty() ||
            actividad.preguntas.any {
                it.idPregunta !in estado.respuestas
            }
        ) return

        val respuestas = actividad.preguntas.map {

            RespuestaEstudianteApi(

                idPregunta = it.idPregunta,

                idAlternativa =
                    estado.respuestas.getValue(
                        it.idPregunta
                    )
            )
        }

        _uiState.value = estado.copy(
            enviando = true,
            error = null
        )

        viewModelScope.launch {

            try {

                val resultado =
                    repository.registrarIntento(
                        actividad.idActividad,
                        respuestas
                    )

                _uiState.value =
                    _uiState.value.copy(
                        resultado = resultado
                    )

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                // Consultar nuevamente el historial
                // antes de permitir otro envio.
                _uiState.value =
                    _uiState.value.copy(

                        historial = null,

                        error = mensajeError(e) +
                                " Actualiza los intentos antes de continuar."
                    )

            } finally {

                _uiState.value =
                    _uiState.value.copy(
                        enviando = false
                    )
            }
        }
    }

    // Volver al listado
    fun cerrarActividad() {

        val estado = _uiState.value

        if (
            estado.enviando ||
            estado.cargandoHistorial
        ) return

        _uiState.value = estado.copy(

            actividadSeleccionada = null,

            respuestas = emptyMap(),

            historial = null,

            resultado = null,

            error = null
        )
    }

    private fun mensajeError(
        error: Exception
    ): String {

        return when (error) {

            is HttpException -> when (error.code()) {

                400 -> "Las respuestas enviadas no son válidas."

                401 -> "Tu sesión ha vencido."

                403 -> "No tienes acceso a esta actividad."

                409 -> "La actividad no está disponible o alcanzaste el límite de intentos."

                503 -> "Uno de los microservicios no está disponible."

                else -> "Error del servidor: ${error.code()}"
            }

            is IOException ->
                "No se pudo conectar con el servidor."

            is IllegalStateException ->
                error.message ?: "Estado inválido."

            else ->
                "Ocurrió un error al procesar la actividad."
        }
    }
}
