package com.example.mpaz_pro_6.network

import retrofit2.http.Body
import retrofit2.http.POST

// Datos que Android enviará al backend
data class LoginRequest(
    val usuario: String,
    val clave: String
)

// Datos del usuario autenticado
data class UsuarioResponse(
    val id: Int,
    val nombre: String,
    val rol: String
)

// Respuesta que enviará Node.js
data class LoginResponse(
    val mensaje: String,
    val token: String,
    val usuario: UsuarioResponse
)

// Funciones disponibles en la API
interface AuthApi {

    @POST("auth/login")
    suspend fun iniciarSesion(
        @Body datos: LoginRequest
    ): LoginResponse
}
