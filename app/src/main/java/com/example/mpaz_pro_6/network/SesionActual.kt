package com.example.mpaz_pro_6.network

object SesionActual {

    var token: String? = null
        private set

    var idUsuario: Int? = null
        private set

    var rol: String? = null
        private set

    fun guardar(
        nuevoToken: String,
        nuevoId: Int,
        nuevoRol: String
    ) {
        token = nuevoToken
        idUsuario = nuevoId
        rol = nuevoRol
    }

    fun cerrar() {
        token = null
        idUsuario = null
        rol = null
    }
}
