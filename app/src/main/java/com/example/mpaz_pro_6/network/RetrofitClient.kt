package com.example.mpaz_pro_6.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    // Microservicio de Usuarios
    private const val USUARIOS_URL =
        "http://127.0.0.1:3001/"

    // Microservicio Académico
    private const val ACADEMICO_URL =
        "http://127.0.0.1:3002/"

    // Conexión con Usuarios
    private val retrofitUsuarios = Retrofit.Builder()
        .baseUrl(USUARIOS_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    // Conexión con Académico
    private val retrofitAcademico = Retrofit.Builder()
        .baseUrl(ACADEMICO_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    // API de autenticación
    val authApi: AuthApi =
        retrofitUsuarios.create(AuthApi::class.java)

    // API académica
    val academicoApi: AcademicoApi =
        retrofitAcademico.create(AcademicoApi::class.java)
}
