package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.ContenidoAcademico
import com.example.mpaz_pro_6.network.RetrofitClient
import com.example.mpaz_pro_6.network.SesionActual
import com.example.mpaz_pro_6.ui.theme.Paleta
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

@Composable
fun PantallaContenidosServidor(navController: NavHostController) {
    var contenidos by remember { mutableStateOf<List<ContenidoAcademico>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val token = SesionActual.token
        if (token.isNullOrBlank()) {
            error = "No existe una sesión activa."
            cargando = false
            return@LaunchedEffect
        }
        try {
            contenidos = RetrofitClient.academicoApi
                .obtenerContenidosAutorizados("Bearer $token").contenidos
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            error = when (e.code()) {
                401 -> "Tu sesión ha vencido."
                403 -> "No tienes permisos para consultar contenidos."
                else -> "Error del servidor: ${e.code()}"
            }
        } catch (e: IOException) {
            error = "No se pudo conectar con el servidor académico."
        } catch (e: Exception) {
            error = "Ocurrió un error al cargar los contenidos."
        } finally {
            cargando = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
            .background(Paleta.Fondo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        EncabezadoInteriorMPAZ(
            navController,
            titulo = "Contenidos autorizados",
            descripcion = "Material educativo que UTP autorizó y el docente te asignó.",
            rol = "ESTUDIANTE"
        )
        Spacer(Modifier.height(18.dp))
        SeccionInteriorMPAZ("Tus contenidos", "Información recuperada desde Gestión Académica")

        when {
            cargando -> CircularProgressIndicator(color = Paleta.Azul)
            error != null -> AvisoInteriorMPAZ(error.orEmpty(), esError = true)
            contenidos.isEmpty() -> AvisoInteriorMPAZ(
                "Todavía no tienes contenidos autorizados y asignados."
            )
            else -> contenidos.forEach { contenido ->
                var expandido by remember(contenido.idContenido) { mutableStateOf(false) }
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(contenido.asignatura,
                            color = Paleta.AzulOscuro,
                            style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.height(4.dp))
                        Text("Unidad: ${contenido.unidad}",
                            color = Paleta.TextoSuave,
                            style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(12.dp))
                        Text(contenido.titulo,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Paleta.Texto)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            contenido.explicacion,
                            color = Paleta.Texto,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            maxLines = if (expandido) Int.MAX_VALUE else 5,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (contenido.explicacion.length > 200) {
                            TextButton(onClick = { expandido = !expandido }) {
                                Text(
                                    if (expandido) "Mostrar menos" else "Leer explicación completa",
                                    color = Paleta.AzulOscuro
                                )
                            }
                        }
                        if (expandido || contenido.explicacion.length <= 200) contenido.ejemplo?.let {
                            Spacer(Modifier.height(10.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = Paleta.AzulClaro)) {
                                Text("Ejemplo: $it", Modifier.padding(12.dp),
                                    color = Paleta.AzulOscuro)
                            }
                        }
                        if (expandido || contenido.explicacion.length <= 200) contenido.ideaClave?.let {
                            Spacer(Modifier.height(10.dp))
                            Card(colors = CardDefaults.cardColors(containerColor = Paleta.AmbarClaro)) {
                                Text("Idea clave: $it", Modifier.padding(12.dp),
                                    color = Paleta.AmbarOscuro)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text("OA: ${contenido.objetivo}",
                            color = Paleta.TextoSuave,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}