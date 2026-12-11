package com.example.mpaz_pro_6.ui.screens

private val prefijoUnidad = Regex("^Unidad\\s+(\\d+)\\b", RegexOption.IGNORE_CASE)

internal fun numeroUnidadMPAZ(titulo: String): Int =
    prefijoUnidad.find(titulo.trim())?.groupValues?.get(1)?.toIntOrNull() ?: Int.MAX_VALUE

internal fun cantidadMPAZ(n: Int, singular: String, plural: String): String =
    "$n ${if (n == 1) singular else plural}"

// El servidor entrega fecha y hora; solo cambiamos su presentación, no la zona horaria.
private val fechaServidorMPAZ = Regex("^(\\d{4})-(\\d{2})-(\\d{2})[ T](\\d{2}):(\\d{2}).*$")
internal fun fechaVisibleMPAZ(valor: String?): String {
    if (valor.isNullOrBlank()) return "Sin registro"
    val m = fechaServidorMPAZ.matchEntire(valor) ?: return valor
    val (anio, mes, dia, hora, minuto) = m.destructured
    return "$dia/$mes/$anio – $hora:$minuto"
}