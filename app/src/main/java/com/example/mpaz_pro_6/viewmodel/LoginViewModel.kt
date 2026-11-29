package com.example.mpaz_pro_6.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.mpaz_pro_6.data.UsuarioDao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.mpaz_pro_6.network.LoginRequest
import com.example.mpaz_pro_6.network.RetrofitClient
import com.example.mpaz_pro_6.network.SesionActual
import retrofit2.HttpException
import java.io.IOException
import kotlinx.coroutines.CancellationException



data class LoginUiState(
    val usuario: String = "",
    val clave: String = "",

    val errorUsuario: String? = null,
    val errorClave: String? = null,
    val errorGeneral: String? = null,

    val cargando: Boolean = false
)


class LoginViewModel(
    private val usuarioDao: UsuarioDao
) : ViewModel() {

    private val _uiState =
        MutableStateFlow(LoginUiState())

    val uiState: StateFlow<LoginUiState> =
        _uiState.asStateFlow()


    fun cambiarUsuario(nuevoUsuario: String) {

        _uiState.value = _uiState.value.copy(
            usuario = nuevoUsuario,
            errorUsuario = null,
            errorGeneral = null
        )
    }

    fun cambiarClave(nuevaClave: String) {

        _uiState.value = _uiState.value.copy(
            clave = nuevaClave,
            errorClave = null,
            errorGeneral = null
        )
    }


    fun validarCampos(): Boolean {

        val estado = _uiState.value

        val errorUsuario =
            if (estado.usuario.isBlank()) {
                "Debes ingresar un usuario."
            } else {
                null
            }

        val errorClave =
            if (estado.clave.isBlank()) {
                "Debes ingresar una clave."
            } else {
                null
            }

        _uiState.value = estado.copy(
            errorUsuario = errorUsuario,
            errorClave = errorClave,
            errorGeneral = null
        )

        return errorUsuario == null &&
                errorClave == null
    }

    fun iniciarSesion(
        onLoginCorrecto: (String) -> Unit
    ) {
        // Verificar los campos del formulario
        if (!validarCampos()) {
            return
        }

        viewModelScope.launch {

            _uiState.value = _uiState.value.copy(
                cargando = true,
                errorGeneral = null
            )

            val estado = _uiState.value

            try {
                // Enviar credenciales al backend Node.js
                val respuesta = RetrofitClient.authApi.iniciarSesion(
                    LoginRequest(
                        usuario = estado.usuario.trim(),
                        clave = estado.clave
                    )
                )

                // Comprobar la respuesta recibida
                if (respuesta.token.isBlank() ||
                    respuesta.usuario.rol !in listOf(
                        "Estudiante", "Docente", "UTP"
                    )
                ) {
                    _uiState.value = _uiState.value.copy(
                        errorGeneral = "Respuesta de sesión no válida."
                    )
                    return@launch
                }

                // Guardar la sesión temporalmente
                SesionActual.guardar(
                    nuevoToken = respuesta.token,
                    nuevoId = respuesta.usuario.id,
                    nuevoRol = respuesta.usuario.rol,
                    nuevoNombre = respuesta.usuario.nombre
                )

                _uiState.value = _uiState.value.copy(
                    errorGeneral = null
                )

                // Mantener la navegación actual por rol
                onLoginCorrecto(respuesta.usuario.rol)

            } catch (e: HttpException) {

                _uiState.value = _uiState.value.copy(
                    errorGeneral = when (e.code()) {
                        400, 401 -> "Usuario o clave incorrectos."
                        else -> "Error del servidor (${e.code()})."
                    }
                )

            } catch (e: IOException) {

                _uiState.value = _uiState.value.copy(
                    errorGeneral = "No se pudo conectar con el servidor."
                )

            } catch (e: CancellationException) {
                throw e

            } catch (e: Exception) {

                _uiState.value = _uiState.value.copy(
                    errorGeneral = "Ocurrió un error al iniciar sesión."
                )

            } finally {

                _uiState.value = _uiState.value.copy(
                    cargando = false
                )
            }
        }
    }

}

class LoginViewModelFactory(
    private val usuarioDao: UsuarioDao
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(
        modelClass: Class<T>
    ): T {

        return LoginViewModel(usuarioDao) as T
    }
}