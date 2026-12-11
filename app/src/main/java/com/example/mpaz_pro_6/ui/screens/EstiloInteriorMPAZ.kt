package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.ui.theme.Paleta

/** Componentes visuales compartidos: mismos colores que la pantalla principal. */
@Composable
fun EncabezadoInteriorMPAZ(
    navController: NavHostController,
    titulo: String,
    descripcion: String,
    rol: String = "DOCENTE"
) {
    val esDocente = rol == "DOCENTE"
    val fondoAvatar = if (esDocente) Paleta.AmbarClaro else Paleta.AzulClaro
    val colorAvatar = if (esDocente) Paleta.AmbarOscuro else Paleta.AzulOscuro
    val inicial = when (rol) { "UTP" -> "U"; "ESTUDIANTE" -> "S"; else -> "D" }
    val etiqueta = when (rol) {
        "ESTUDIANTE" -> "MIS APRENDIZAJES"
        "UTP" -> "REVISIÓN ACADÉMICA"
        else -> "GESTIÓN DOCENTE"
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(44.dp)
                .background(fondoAvatar, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(inicial, color = colorAvatar,
                fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(etiqueta, fontSize = 11.sp, color = Paleta.TextoSuave)
            Text(titulo, color = Paleta.Texto, fontSize = 21.sp,
                fontWeight = FontWeight.Bold)
        }
    }

    Spacer(Modifier.height(8.dp))
    OutlinedButton(
        onClick = { navController.popBackStack() },
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Paleta.AzulOscuro)
    ) { Text("Volver") }

    Spacer(Modifier.height(12.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Paleta.AzulOscuro),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
            // El título ya aparece en el encabezado. No lo repetimos.
            Text(
                descripcion,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.96f),
                lineHeight = 19.sp
            )
        }
    }
}

@Composable
fun SeccionInteriorMPAZ(titulo: String, descripcion: String? = null) {
    Text(titulo, fontSize = 17.sp, fontWeight = FontWeight.Bold,
        color = Paleta.Texto)
    if (!descripcion.isNullOrBlank()) {
        Spacer(Modifier.height(4.dp))
        Text(descripcion, fontSize = 12.sp, color = Paleta.TextoSuave)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
fun TarjetaInteriorMPAZ(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(12.dp), content = content)
    }
}

@Composable
fun AvisoInteriorMPAZ(
    texto: String,
    esError: Boolean = false,
    exito: Boolean = false
) {
    val fondo = when {
        esError -> Paleta.RojoClaro
        exito -> Paleta.VerdeClaro
        else -> Paleta.AzulClaro
    }
    val color = when {
        esError -> Paleta.RojoOscuro
        exito -> Paleta.VerdeOscuro
        else -> Paleta.AzulOscuro
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = fondo)
    ) {
        Text(texto, Modifier.padding(14.dp), color = color, fontSize = 13.sp)
    }
}

@Composable
fun EtiquetaEstadoMPAZ(estado: String) {
    val colorFondo = when (estado) {
        "AUTORIZADA" -> Paleta.VerdeClaro
        "RECHAZADA" -> Paleta.RojoClaro
        "EN_REVISION" -> Paleta.AmbarClaro
        else -> Paleta.AzulClaro
    }
    val colorTexto = when (estado) {
        "AUTORIZADA" -> Paleta.VerdeOscuro
        "RECHAZADA" -> Paleta.RojoOscuro
        "EN_REVISION" -> Paleta.AmbarOscuro
        else -> Paleta.AzulOscuro
    }
    Box(
        modifier = Modifier.background(colorFondo, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(if (estado == "EN_REVISION") "EN REVISIÓN" else estado.replace('_', ' '), fontSize = 11.sp,
            fontWeight = FontWeight.Bold, color = colorTexto)
    }
}

/** Acción secundaria que siempre usa azul cuando está disponible. */
@Composable
fun BotonActualizarMPAZ(
    texto: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (enabled) Paleta.Azul else Paleta.Borde),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = Paleta.AzulOscuro,
            disabledContentColor = Paleta.TextoSuave
        )
    ) { Text(texto, fontWeight = FontWeight.Medium) }
}