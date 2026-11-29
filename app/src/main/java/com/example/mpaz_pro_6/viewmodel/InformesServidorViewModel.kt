
package com.example.mpaz_pro_6.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpaz_pro_6.network.InformePedagogicoApi
import com.example.mpaz_pro_6.repository.ResultadosRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class InformesServidorUiState(
    val informes: List<InformePedagogicoApi> = emptyList(),
    val seleccionado: InformePedagogicoApi? = null,
    val cargando: Boolean = false,
    val validando: Boolean = false,
    val error: String? = null,
    val mensaje: String? = null
)

class InformesServidorViewModel(
    private val repository: ResultadosRepository =
        ResultadosRepository()
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(InformesServidorUiState())

    val uiState = _uiState.asStateFlow()

    // Consultar informes disponibles del docente
    fun cargar() {

        val estado = _uiState.value

        if (estado.cargando || estado.validando) return

        _uiState.value = estado.copy(
            cargando = true,
            seleccionado = null,
            error = null,
            mensaje = null
        )

        viewModelScope.launch {

            try {

                val respuesta =
                    repository.obtenerMisInformes()

                _uiState.value =
                    _uiState.value.copy(
                        informes = respuesta.informes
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

    // Consultar el detalle actualizado de un informe
    fun abrirInforme(
        idUnidad: Int,
        idEstudiante: Int
    ) {

        val estado = _uiState.value

        if (estado.cargando || estado.validando) return

        _uiState.value = estado.copy(
            cargando = true,
            error = null,
            mensaje = null
        )

        viewModelScope.launch {

            try {

                val informe =
                    repository.obtenerInforme(
                        idUnidad,
                        idEstudiante
                    )

                actualizarInforme(informe)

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

    // Validar manualmente el informe en el backend
    fun validarInforme() {

        val estado = _uiState.value

        val informe =
            estado.seleccionado ?: return

        if (
            estado.cargando ||
            estado.validando ||
            informe.estado == "VALIDADO"
        ) return

        _uiState.value = estado.copy(
            validando = true,
            error = null,
            mensaje = null
        )

        viewModelScope.launch {

            try {

                val actualizado =
                    repository.validarInforme(
                        informe.idUnidad,
                        informe.idEstudiante
                    )

                actualizarInforme(actualizado)

                _uiState.value =
                    _uiState.value.copy(
                        mensaje =
                            "Informe validado correctamente."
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
                        validando = false
                    )
            }
        }
    }

    private fun actualizarInforme(
        informe: InformePedagogicoApi
    ) {

        val estado = _uiState.value

        val informesActualizados =
            estado.informes.map {

                if (
                    it.idUnidad == informe.idUnidad &&
                    it.idEstudiante == informe.idEstudiante
                ) {
                    informe
                } else {
                    it
                }
            }

        _uiState.value = estado.copy(
            seleccionado = informe,
            informes = informesActualizados
        )
    }

    fun cerrarInforme() {

        val estado = _uiState.value

        if (estado.cargando || estado.validando) return

        _uiState.value = estado.copy(
            seleccionado = null,
            error = null,
            mensaje = null
        )
    }

    private fun mensajeError(e: Exception): String {

        return when (e) {

            is HttpException -> when (e.code()) {

                401 -> "Tu sesión ha vencido."

                403 -> "No tienes permiso para consultar este informe."

                404 -> "El estudiante todavía no tiene resultados disponibles."

                503 -> "Uno de los microservicios no está disponible."

                else -> "Error del servidor: ${e.code()}"
            }

            is IOException ->
                "No se pudo conectar con el servidor de Resultados."

            is IllegalStateException ->
                e.message ?: "Estado inválido."

            else ->
                "Ocurrió un error al procesar los informes."
        }
    }
}
