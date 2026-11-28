package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

@Composable
fun PantallaMisUnidadesServidor(navController: NavHostController) {
    val scope = rememberCoroutineScope()
    var unidades by remember { mutableStateOf<List<UnidadPropiaApi>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var procesandoId by remember { mutableStateOf<Int?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }

    suspend fun cargar() {
        val token = SesionActual.token
            ?: throw IllegalStateException("No existe una sesión activa")
        unidades = RetrofitClient.academicoApi
            .obtenerMisUnidades("Bearer $token").unidades
    }

    LaunchedEffect(Unit) {
        try {
            cargar()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMensaje = "No se pudieron cargar tus unidades."
        } finally {
            cargando = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Mis unidades académicas", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { navController.popBackStack() }) { Text("Volver") }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            enabled = !cargando && procesandoId == null,
            onClick = {
                scope.launch {
                    cargando = true
                    errorMensaje = null
                    mensaje = null
                    try {
                        cargar()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        errorMensaje = "No se pudieron actualizar las unidades."
                    } finally {
                        cargando = false
                    }
                }
            }
        ) { Text("Actualizar lista") }

        Spacer(Modifier.height(16.dp))
        if (cargando) CircularProgressIndicator()
        else if (unidades.isEmpty()) Text("Aún no has creado unidades académicas.")

        unidades.forEach { unidad ->
            Card(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(unidad.asignatura, style = MaterialTheme.typography.labelLarge)
                    Text(unidad.titulo, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text("Estado: ${unidad.estado} · Versión: ${unidad.version}")
                    Text("Contenidos: ${unidad.totalContenidos}")

                    if (unidad.resultadoUltimaRevision == "RECHAZADA" &&
                        !unidad.observacion.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Observación de UTP:", style = MaterialTheme.typography.titleSmall)
                        Text(unidad.observacion)
                    }

                    Spacer(Modifier.height(10.dp))
                    when (unidad.estado) {
                        "RECHAZADA" -> {
                            Button(
                                enabled = procesandoId == null,
                                onClick = {
                                    val token = SesionActual.token
                                    if (token.isNullOrBlank()) {
                                        errorMensaje = "Sesión no disponible."
                                    } else {
                                        scope.launch {
                                            procesandoId = unidad.idUnidad
                                            errorMensaje = null
                                            mensaje = null
                                            try {
                                                val respuesta = RetrofitClient.academicoApi
                                                    .iniciarCorreccion(
                                                        "Bearer $token", unidad.idUnidad
                                                    )
                                                mensaje = "${respuesta.mensaje}. " +
                                                        "Versión ${respuesta.version}. " +
                                                        "Ahora puedes editar sus contenidos."
                                                cargar()
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: HttpException) {
                                                errorMensaje = when (e.code()) {
                                                    401 -> "Sesión vencida."
                                                    403 -> "No tienes permiso para esta unidad."
                                                    409 -> "La unidad ya cambió de estado."
                                                    else -> "Error HTTP ${e.code()}"
                                                }
                                            } catch (e: IOException) {
                                                errorMensaje = "No se pudo conectar al servidor."
                                            } catch (e: Exception) {
                                                errorMensaje = "No se pudo iniciar la corrección."
                                            } finally {
                                                procesandoId = null
                                            }
                                        }
                                    }
                                }
                            ) {
                                Text(if (procesandoId == unidad.idUnidad)
                                    "Preparando..." else "Iniciar corrección")
                            }
                        }
                        "BORRADOR" -> {
                            OutlinedButton(
                                enabled = procesandoId == null,
                                onClick = { navController.navigate("crear_contenido_servidor") }
                            ) { Text("Crear o editar contenidos") }
                        }
                        "EN_REVISION" -> Text("Esperando decisión de UTP.")
                        "AUTORIZADA" -> Text("Unidad autorizada, sin edición directa.")
                    }
                }
            }
        }

        mensaje?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.primary)
        }
        errorMensaje?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}