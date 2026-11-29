
package com.example.mpaz_pro_6.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mpaz_pro_6.network.ContenidoAcademico
import com.example.mpaz_pro_6.network.RetrofitClient
import com.example.mpaz_pro_6.network.SesionActual
import com.example.mpaz_pro_6.repository.ResultadosRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class ContenidosServidorUiState(

    val contenidos: List<ContenidoAcademico> =
        emptyList(),

    val completados: Set<Int> =
        emptySet(),

    val cargando: Boolean = true,

    val progresoDisponible: Boolean = false,

    val guardandoContenido: Int? = null,

    val error: String? = null,

    val mensaje: String? = null
)

class ContenidosServidorViewModel(
    private val repository: ResultadosRepository =
        ResultadosRepository()
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(
            ContenidosServidorUiState()
        )

    val uiState = _uiState.asStateFlow()

    // Cargar contenidos y progreso desde los servidores
    fun cargar() {

        viewModelScope.launch {

            _uiState.value =
                ContenidosServidorUiState()

            try {

                val token = SesionActual.token

                check(!token.isNullOrBlank()) {
                    "No existe una sesion activa"
                }

                // Consultar contenidos desde Academico
                val contenidos =
                    RetrofitClient.academicoApi
                        .obtenerContenidosAutorizados(
                            "Bearer $token"
                        ).contenidos

                _uiState.value =
                    _uiState.value.copy(
                        contenidos = contenidos
                    )

                // Consultar progreso desde Resultados
                val progreso =
                    repository.obtenerMiProgreso()

                val completados =
                    progreso.unidades.flatMap {
                        it.contenidosCompletados
                    }.toSet()

                _uiState.value =
                    _uiState.value.copy(
                        completados = completados,
                        progresoDisponible = true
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

    // Registrar contenido como completado
    fun completarContenido(idContenido: Int) {

        val estado = _uiState.value

        if (
            estado.cargando ||
            !estado.progresoDisponible ||
            estado.guardandoContenido != null ||
            idContenido in estado.completados ||
            estado.contenidos.none {
                it.idContenido == idContenido
            }
        ) {
            return
        }

        _uiState.value = estado.copy(
            guardandoContenido = idContenido,
            error = null,
            mensaje = null
        )

        viewModelScope.launch {

            try {

                val respuesta =
                    repository.completarContenido(
                        idContenido
                    )

                check(
                    respuesta.completado &&
                            respuesta.idContenido == idContenido
                ) {
                    "Respuesta de progreso invalida"
                }

                _uiState.value =
                    _uiState.value.copy(

                        completados =
                            _uiState.value.completados +
                                    idContenido,

                        mensaje = respuesta.mensaje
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
                        guardandoContenido = null
                    )
            }
        }
    }

    private fun mensajeError(
        error: Exception
    ): String {

        return when (error) {

            is HttpException -> when (error.code()) {

                401 -> "Tu sesion ha vencido."

                403 -> "No tienes permiso para esta operacion."

                409 -> "La operacion no esta disponible."

                503 -> "Uno de los servicios no esta disponible."

                else -> "Error del servidor: ${error.code()}"
            }

            is IOException ->
                "No se pudo conectar con el servidor."

            is IllegalStateException ->
                error.message ?: "Estado invalido."

            else ->
                "Ocurrio un error al consultar los datos."
        }
    }
}
