package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

@Composable
fun PantallaCrearContenidoServidor(navController: NavHostController) {
    val scope = rememberCoroutineScope()
    var opciones by remember { mutableStateOf<List<OpcionUnidad>>(emptyList()) }
    var seleccionada by remember { mutableStateOf<OpcionUnidad?>(null) }
    var contenidos by remember { mutableStateOf<List<ContenidoEditableApi>>(emptyList()) }
    var editandoId by remember { mutableStateOf<Int?>(null) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var explicacion by rememberSaveable { mutableStateOf("") }
    var cargando by remember { mutableStateOf(true) }
    var cargandoContenidos by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }
    var enviandoRevision by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }

    fun limpiarFormulario() {
        editandoId = null
        titulo = ""
        explicacion = ""
    }

    // Consultar solo las unidades propias en BORRADOR.
    LaunchedEffect(Unit) {
        try {
            val token = SesionActual.token
                ?: throw IllegalStateException("Sesión no disponible")
            opciones = RetrofitClient.academicoApi
                .obtenerOpcionesDocente("Bearer $token").opciones
            seleccionada = opciones.firstOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMensaje = "No se pudieron cargar las unidades."
        } finally {
            cargando = false
        }
    }

    // La lista se actualiza cada vez que cambia la unidad elegida.
    LaunchedEffect(seleccionada?.idUnidad) {
        val idUnidad = seleccionada?.idUnidad
        contenidos = emptyList()
        limpiarFormulario()
        errorMensaje = null
        if (idUnidad == null) return@LaunchedEffect

        cargandoContenidos = true
        try {
            val token = SesionActual.token
                ?: throw IllegalStateException("Sesión no disponible")
            contenidos = RetrofitClient.academicoApi
                .obtenerContenidosDeUnidad("Bearer $token", idUnidad).contenidos
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMensaje = "No se pudieron consultar los contenidos de la unidad."
        } finally {
            cargandoContenidos = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Text("Crear y editar contenidos", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { navController.popBackStack() }) { Text("Volver") }
        Spacer(Modifier.height(20.dp))

        if (cargando) {
            CircularProgressIndicator()
        } else {
            Text("Selecciona una unidad y objetivo:", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            opciones.forEach { opcion ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    RadioButton(
                        selected = seleccionada == opcion,
                        enabled = !guardando && !enviandoRevision,
                        onClick = {
                            seleccionada = opcion
                            mensaje = null
                        }
                    )
                    Column {
                        Text(opcion.asignatura)
                        Text(opcion.unidad)
                        Text("OA: ${opcion.objetivo}")
                    }
                }
            }
            if (opciones.isEmpty()) Text("No tienes unidades en borrador disponibles.")
            Spacer(Modifier.height(16.dp))

            Text("Contenidos existentes", style = MaterialTheme.typography.titleMedium)
            if (cargandoContenidos) CircularProgressIndicator()
            else if (seleccionada != null && contenidos.isEmpty()) {
                Text("Esta unidad aún no tiene contenidos.")
            }
            contenidos.forEach { contenido ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(contenido.titulo, style = MaterialTheme.typography.titleSmall)
                        Text(contenido.explicacion, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(6.dp))
                        OutlinedButton(
                            enabled = !guardando && !enviandoRevision && !cargandoContenidos,
                            onClick = {
                                editandoId = contenido.idContenido
                                titulo = contenido.titulo
                                explicacion = contenido.explicacion
                                mensaje = null
                                errorMensaje = null
                            }
                        ) { Text("Editar contenido") }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                if (editandoId == null) "Nuevo contenido" else "Editar contenido #$editandoId",
                style = MaterialTheme.typography.titleMedium
            )
            OutlinedTextField(
                value = titulo,
                onValueChange = { if (it.length <= 150) titulo = it },
                label = { Text("Título del contenido") },
                singleLine = true,
                enabled = seleccionada != null && !guardando && !enviandoRevision,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = explicacion,
                onValueChange = { if (it.length <= 4000) explicacion = it },
                label = { Text("Explicación") },
                minLines = 4,
                enabled = seleccionada != null && !guardando && !enviandoRevision,
                modifier = Modifier.fillMaxWidth()
            )
            if (editandoId != null) {
                Spacer(Modifier.height(6.dp))
                TextButton(onClick = { limpiarFormulario() }, enabled = !guardando) {
                    Text("Cancelar edición")
                }
            }
            Spacer(Modifier.height(16.dp))

            Button(
                enabled = !guardando && !enviandoRevision && !cargandoContenidos &&
                        seleccionada != null && titulo.isNotBlank() &&
                        explicacion.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val opcion = seleccionada
                    val token = SesionActual.token
                    if (opcion == null || token.isNullOrBlank()) {
                        errorMensaje = "Selecciona una unidad e inicia sesión."
                    } else {
                        scope.launch {
                            guardando = true
                            errorMensaje = null
                            mensaje = null
                            try {
                                val id = editandoId
                                val confirmacion: String
                                if (id == null) {
                                    val respuesta = RetrofitClient.academicoApi.crearContenido(
                                        "Bearer $token",
                                        CrearContenidoRequest(
                                            opcion.idUnidad, opcion.idOa,
                                            titulo.trim(), explicacion.trim()
                                        )
                                    )
                                    confirmacion = "${respuesta.mensaje}. Estado: ${respuesta.contenido.estado}"
                                } else {
                                    val respuesta = RetrofitClient.academicoApi.editarContenido(
                                        "Bearer $token", id,
                                        EditarContenidoRequest(titulo.trim(), explicacion.trim())
                                    )
                                    confirmacion = respuesta.mensaje
                                }
                                // La escritura ya fue confirmada por el servidor.
                                limpiarFormulario()
                                mensaje = confirmacion
                                try {
                                    contenidos = RetrofitClient.academicoApi.obtenerContenidosDeUnidad(
                                        "Bearer $token", opcion.idUnidad
                                    ).contenidos
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    errorMensaje = "Guardado confirmado, pero la lista no pudo actualizarse. Reabre esta pantalla."
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: HttpException) {
                                errorMensaje = when (e.code()) {
                                    400 -> "Revisa el título y la explicación."
                                    401 -> "Sesión vencida."
                                    403 -> "No tienes permiso para modificar este contenido."
                                    404 -> "La unidad o el contenido no existe."
                                    409 -> "La unidad ya no permite cambios."
                                    else -> "Error HTTP ${e.code()}"
                                }
                            } catch (e: IOException) {
                                errorMensaje = "No se pudo conectar al servidor."
                            } catch (e: Exception) {
                                errorMensaje = "No se pudo guardar el contenido."
                            } finally {
                                guardando = false
                            }
                        }
                    }
                }
            ) { Text(if (guardando) "Guardando..." else if (editandoId == null)
                "Guardar borrador" else "Guardar cambios") }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                enabled = seleccionada != null && contenidos.isNotEmpty() &&
                        !cargandoContenidos && !guardando && !enviandoRevision && editandoId == null &&
                        titulo.isBlank() && explicacion.isBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val opcion = seleccionada
                    val token = SesionActual.token
                    if (opcion == null || token.isNullOrBlank()) {
                        errorMensaje = "Selecciona una unidad e inicia sesión."
                    } else {
                        scope.launch {
                            enviandoRevision = true
                            errorMensaje = null
                            mensaje = null
                            try {
                                val respuesta = RetrofitClient.academicoApi.enviarUnidadRevision(
                                    "Bearer $token", opcion.idUnidad
                                )
                                opciones = opciones.filterNot { it.idUnidad == opcion.idUnidad }
                                seleccionada = opciones.firstOrNull()
                                mensaje = respuesta.mensaje
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: HttpException) {
                                errorMensaje = when (e.code()) {
                                    400 -> "La unidad necesita contenidos antes de enviarse."
                                    401 -> "Sesión vencida."
                                    403 -> "No tienes permiso para enviar la unidad."
                                    409 -> "La unidad ya no está en borrador."
                                    else -> "Error HTTP ${e.code()}"
                                }
                            } catch (e: IOException) {
                                errorMensaje = "No se pudo conectar al servidor."
                            } catch (e: Exception) {
                                errorMensaje = "No se pudo enviar la unidad."
                            } finally {
                                enviandoRevision = false
                            }
                        }
                    }
                }
            ) { Text(if (enviandoRevision) "Enviando..." else "Enviar a revisión UTP") }
        }

        mensaje?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = MaterialTheme.colorScheme.primary)
        }
        errorMensaje?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}