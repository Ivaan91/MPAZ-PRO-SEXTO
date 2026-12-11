package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.*
import com.example.mpaz_pro_6.ui.theme.Paleta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

@Composable
fun PantallaMisUnidadesServidor(navController: NavHostController, unidadId: Int = 0) {
    val scope = rememberCoroutineScope()
    var unidades by remember { mutableStateOf<List<UnidadPropiaApi>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var procesandoId by remember { mutableStateOf<Int?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }
    var confirmarEnvio by remember { mutableStateOf<UnidadPropiaApi?>(null) }

    suspend fun cargar() {
        val token = SesionActual.token
            ?: throw IllegalStateException("No existe una sesión activa")
        unidades = RetrofitClient.academicoApi
            .obtenerMisUnidades("Bearer $token").unidades.filter { unidadId == 0 || it.idUnidad == unidadId }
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

    confirmarEnvio?.let { unidad ->
        AlertDialog(
            onDismissRequest = { confirmarEnvio = null },
            title = { Text("Enviar a revisión") },
            text = { Text("¿Enviar ${unidad.titulo} a UTP? No podrás editarla mientras esté en revisión. Comprueba que el contenido y las actividades estén listos.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEnvio = null
                    procesandoId = unidad.idUnidad
                    scope.launch {
                        errorMensaje = null
                        mensaje = null
                        try {
                            val token = SesionActual.token ?: throw IllegalStateException("Sesión no disponible")
                            val respuesta = RetrofitClient.academicoApi.enviarUnidadRevision("Bearer $token", unidad.idUnidad)
                            mensaje = respuesta.mensaje
                            cargar()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: HttpException) {
                            errorMensaje = when (e.code()) {
                                400 -> "Revisa que la unidad tenga contenido."
                                401 -> "Sesión vencida."
                                403 -> "No tienes permiso para enviar esta unidad."
                                409 -> "La unidad cambió de estado. Actualiza la lista."
                                else -> "No se pudo enviar (HTTP ${e.code()})."
                            }
                        } catch (e: Exception) {
                            errorMensaje = "No se pudo confirmar el envío. Actualiza la lista antes de volver a intentarlo."
                        } finally {
                            procesandoId = null
                        }
                    }
                }) { Text("Enviar a UTP") }
            },
            dismissButton = { TextButton(onClick = { confirmarEnvio = null }) { Text("Cancelar") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paleta.Fondo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        EncabezadoInteriorMPAZ(
            navController,
            titulo = if (unidadId == 0) "Mis unidades" else "Gestionar unidad",
            descripcion = "Elige el siguiente paso de tu unidad."
        )
        Spacer(Modifier.height(18.dp))
        if (unidadId == 0) SeccionInteriorMPAZ("Mis unidades")

        BotonActualizarMPAZ(
            texto = "Actualizar lista",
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
        )

        Spacer(Modifier.height(14.dp))
        if (cargando) CircularProgressIndicator(color = Paleta.Azul)
        else if (unidades.isEmpty()) {
            AvisoInteriorMPAZ("Aún no has creado unidades académicas.")
        }

        unidades.sortedWith(compareBy({ numeroUnidadMPAZ(it.titulo) }, { it.idUnidad })).forEach { unidad ->
            TarjetaInteriorMPAZ(Modifier.padding(bottom = 12.dp)) {
                Text(
                    unidad.asignatura,
                    color = Paleta.AzulOscuro,
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    unidad.titulo,
                    color = Paleta.Texto,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtiquetaEstadoMPAZ(unidad.estado)
                    Spacer(Modifier.width(10.dp))
                    Text("Versión ${unidad.version}", color = Paleta.TextoSuave,
                        style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(9.dp))
                Text(
                    if (unidad.totalContenidos == 1) "1 contenido educativo"
                    else "${unidad.totalContenidos} contenidos educativos",
                    color = Paleta.TextoSuave
                )

                if (unidad.resultadoUltimaRevision == "RECHAZADA" &&
                    !unidad.observacion.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Card(colors = CardDefaults.cardColors(containerColor = Paleta.AmbarClaro)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Observación de UTP", color = Paleta.AmbarOscuro,
                                fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(unidad.observacion, color = Paleta.Texto)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                when (unidad.estado) {
                    "RECHAZADA" -> {
                        Button(
                            enabled = procesandoId == null,
                            modifier = Modifier.fillMaxWidth(),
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
                                                .iniciarCorreccion("Bearer $token", unidad.idUnidad)
                                            mensaje = "${respuesta.mensaje}. Versión ${respuesta.version}. " +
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
                            Text(if (procesandoId == unidad.idUnidad) "Preparando..." else "Iniciar corrección")
                        }
                    }
                    "BORRADOR" -> {
                        Button(modifier = Modifier.fillMaxWidth(), enabled = procesandoId == null,
                            onClick = { navController.navigate("crear_contenido_servidor?unidadId=${unidad.idUnidad}") }) { Text("1. Preparar contenidos") }
                        OutlinedButton(modifier = Modifier.fillMaxWidth(), enabled = procesandoId == null,
                            onClick = { navController.navigate("actividades_docente_servidor?unidadId=${unidad.idUnidad}") }) { Text("2. Crear actividades e intentos") }
                        OutlinedButton(modifier = Modifier.fillMaxWidth(), enabled = procesandoId == null && unidad.totalContenidos > 0,
                            onClick = { confirmarEnvio = unidad }) { Text("3. Enviar a UTP") }
                    }
                    "EN_REVISION" -> AvisoInteriorMPAZ("Esperando decisión de UTP.")
                    "AUTORIZADA" -> {
                        AvisoInteriorMPAZ("Unidad autorizada. La edición está bloqueada.")
                        Button(modifier = Modifier.fillMaxWidth(), onClick = { navController.navigate("asignaciones_servidor?unidadId=${unidad.idUnidad}") }) { Text("Asignar a estudiantes") }
                        OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { navController.navigate("lista_informes") }) { Text("Ver informes pedagógicos") }
                    }
                }
            }
        }

        mensaje?.let {
            Spacer(Modifier.height(8.dp))
            AvisoInteriorMPAZ(it, exito = true)
        }
        errorMensaje?.let {
            Spacer(Modifier.height(8.dp))
            AvisoInteriorMPAZ(it, esError = true)
        }
    }
}