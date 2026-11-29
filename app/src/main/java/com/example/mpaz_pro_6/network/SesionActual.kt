package com.example.mpaz_pro_6.network

object SesionActual {

    var token: String? = null
        private set

    var idUsuario: Int? = null
        private set

    var rol: String? = null
        private set

    var nombre: String? = null
        private set

    fun guardar(
        nuevoToken: String,
        nuevoId: Int,
        nuevoRol: String,
        nuevoNombre: String? = null
    ) {
        token = nuevoToken
        idUsuario = nuevoId
        rol = nuevoRol
        nombre = nuevoNombre
    }

    fun cerrar() {
        token = null
        idUsuario = null
        rol = null
        nombre = null
    }
}