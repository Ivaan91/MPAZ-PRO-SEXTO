package com.example.mpaz_pro_6.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = Paleta.Azul,
    onPrimary = Color.White,
    secondary = Paleta.AzulOscuro,
    secondaryContainer = Paleta.AzulClaro,
    onSecondaryContainer = Paleta.AzulOscuro,
    primaryContainer = Paleta.AzulClaro,
    onPrimaryContainer = Paleta.AzulOscuro,
    onSecondary = Color.White,
    tertiary = Paleta.Ambar,
    onTertiary = Paleta.Texto,
    background = Paleta.Fondo,
    onBackground = Paleta.Texto,
    surface = Color.White,
    onSurface = Paleta.Texto,
    surfaceVariant = Paleta.AzulClaro,
    onSurfaceVariant = Paleta.TextoSuave,
    outline = Paleta.Borde,
    error = Paleta.Rojo,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Paleta.Azul,
    onPrimary = Color.White,
    secondary = Paleta.Ambar,
    onSecondary = Paleta.Texto,
    background = Color(0xFF0F172A),
    onBackground = Color.White,
    surface = Color(0xFF1E293B),
    onSurface = Color.White,
    error = Paleta.Rojo,
    onError = Color.White
)

@Composable
fun MPAZPRO6Theme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}