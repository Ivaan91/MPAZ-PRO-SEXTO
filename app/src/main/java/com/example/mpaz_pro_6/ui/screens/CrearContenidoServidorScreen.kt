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
fun PantallaCrearContenidoServidor(
    navController: NavHostController
) {
    var opciones by remember {
        mutableStateOf<List<OpcionUnidad>>(emptyList())
    }

    var seleccionada by remember {
        mutableStateOf<OpcionUnidad?>(null)
    }

    var titulo by rememberSaveable { mutableStateOf("") }
    var explicacion by rememberSaveable { mutableStateOf("") }

    var cargando by remember { mutableStateOf(true) }
    var guardando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var enviandoRevision by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    // Cargar las unidades disponibles
    LaunchedEffect(Unit) {
        try {
            val token = SesionActual.token
                ?: throw IllegalStateException("Sesión no disponible")

            val respuesta = RetrofitClient.academicoApi
                .obtenerOpcionesDocente("Bearer $token")

            opciones = respuesta.opciones
            seleccionada = opciones.firstOrNull()

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "No se pudieron cargar las unidades."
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
        Text(
            "Crear contenido educativo",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { navController.popBackStack() }
        ) {
            Text("Volver")
        }

        Spacer(Modifier.height(20.dp))

        if (cargando) {
            CircularProgressIndicator()
        } else {
            Text(
                "Selecciona una unidad y objetivo:",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(Modifier.height(8.dp))

            opciones.forEach { opcion ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    RadioButton(
                        selected = seleccionada == opcion,
                        onClick = { seleccionada = opcion }
                    )

                    Column {
                        Text(opcion.asignatura)
                        Text(opcion.unidad)
                        Text("OA: ${opcion.objetivo}")
                    }
                }
            }

            if (opciones.isEmpty()) {
                Text("No hay unidades en borrador disponibles.")
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = { Text("Título del contenido") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = explicacion,
                onValueChange = { explicacion = it },
                label = { Text("Explicación") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(16.dp))

            Button(
                enabled = !guardando &&
                        seleccionada != null &&
                        titulo.isNotBlank() &&
                        titulo.length <= 150 &&
                        explicacion.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val opcion = seleccionada
                    val token = SesionActual.token

                    if (opcion != null && !token.isNullOrBlank()) {
                        scope.launch {
                            guardando = true
                            error = null
                            mensaje = null

                            try {
                                val respuesta =
                                    RetrofitClient.academicoApi
                                        .crearContenido(
                                            "Bearer $token",
                                            CrearContenidoRequest(
                                                idUnidad = opcion.idUnidad,
                                                idOa = opcion.idOa,
                                                titulo = titulo.trim(),
                                                explicacion = explicacion.trim()
                                            )
                                        )

                                mensaje =
                                    "${respuesta.mensaje}. Estado: ${respuesta.contenido.estado}"

                                titulo = ""
                                explicacion = ""

                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: HttpException) {
                                error = when (e.code()) {
                                    401 -> "La sesión no es válida."
                                    403 -> "No tienes permisos."
                                    409 -> "La unidad ya no está en borrador."
                                    else -> "Error HTTP ${e.code()}"
                                }
                            } catch (e: IOException) {
                                error = "No se pudo conectar con Node.js."
                            } catch (e: Exception) {
                                error = "No se pudo guardar el contenido."
                            } finally {
                                guardando = false
                            }
                        }
                    }
                }
            ) {
                Text(if (guardando) "Guardando..." else "Guardar borrador")
            }

            Spacer(Modifier.height(12.dp))

            OutlinedButton(
                enabled = seleccionada != null &&
                        !guardando &&
                        !enviandoRevision,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val opcion = seleccionada
                    val token = SesionActual.token

                    if (opcion == null || token.isNullOrBlank()) {
                        error = "Debes seleccionar una unidad e iniciar sesión."
                    } else {
                        scope.launch {
                            enviandoRevision = true
                            error = null
                            mensaje = null

                            try {
                                val respuesta =
                                    RetrofitClient.academicoApi
                                        .enviarUnidadRevision(
                                            "Bearer $token",
                                            opcion.idUnidad
                                        )

                                mensaje = respuesta.mensaje

                                // Quitar la unidad enviada de las opciones
                                opciones = opciones.filterNot {
                                    it.idUnidad == opcion.idUnidad
                                }

                                seleccionada = opciones.firstOrNull()

                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: HttpException) {
                                error = when (e.code()) {
                                    400 -> "La unidad debe tener contenidos antes de enviarse."
                                    401 -> "Tu sesión no es válida."
                                    403 -> "No tienes permiso para enviar esta unidad."
                                    409 -> "La unidad ya no está en borrador."
                                    else -> "Error HTTP ${e.code()}"
                                }
                            } catch (e: IOException) {
                                error = "No se pudo conectar con el servidor."
                            } catch (e: Exception) {
                                error = "No se pudo enviar la unidad."
                            } finally {
                                enviandoRevision = false
                            }
                        }
                    }
                }
            ) {
                Text(
                    if (enviandoRevision) "Enviando..."
                    else "Enviar a revisión UTP"
                )
            }
        }

        mensaje?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = MaterialTheme.colorScheme.primary)
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}