
package com.example.mpaz_pro_6.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    // Microservicio de Usuarios
    private const val USUARIOS_URL =
        "http://127.0.0.1:3001/"

    // Microservicio Academico
    private const val ACADEMICO_URL =
        "http://127.0.0.1:3002/"

    // Microservicio de Resultados
    private const val RESULTADOS_URL =
        "http://127.0.0.1:3003/"

    // Conexion con Usuarios
    private val retrofitUsuarios = Retrofit.Builder()
        .baseUrl(USUARIOS_URL)
        .addConverterFactory(
            GsonConverterFactory.create()
        )
        .build()

    // Conexion con Academico
    private val retrofitAcademico = Retrofit.Builder()
        .baseUrl(ACADEMICO_URL)
        .addConverterFactory(
            GsonConverterFactory.create()
        )
        .build()

    // Conexion con Resultados
    private val retrofitResultados = Retrofit.Builder()
        .baseUrl(RESULTADOS_URL)
        .addConverterFactory(
            GsonConverterFactory.create()
        )
        .build()

    // API de autenticacion
    val authApi: AuthApi =
        retrofitUsuarios.create(
            AuthApi::class.java
        )

    // API academica
    val academicoApi: AcademicoApi =
        retrofitAcademico.create(
            AcademicoApi::class.java
        )

    // API de resultados
    val resultadosApi: ResultadosApi =
        retrofitResultados.create(
            ResultadosApi::class.java
        )
}
