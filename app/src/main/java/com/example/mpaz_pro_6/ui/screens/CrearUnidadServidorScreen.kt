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
fun PantallaCrearUnidadServidor(
    navController: NavHostController
) {
    val scope = rememberCoroutineScope()

    var asignaturas by remember {
        mutableStateOf<List<AsignaturaCatalogo>>(emptyList())
    }

    var objetivos by remember {
        mutableStateOf<List<ObjetivoCatalogo>>(emptyList())
    }

    var idAsignatura by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    var idOa by rememberSaveable {
        mutableStateOf<Int?>(null)
    }

    var titulo by rememberSaveable {
        mutableStateOf("")
    }

    var descripcion by rememberSaveable {
        mutableStateOf("")
    }

    var cargando by remember { mutableStateOf(true) }
    var guardando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }

    // Cargar asignaturas y objetivos desde Node.js
    LaunchedEffect(Unit) {
        try {
            val token = SesionActual.token

            if (token.isNullOrBlank()) {
                errorMensaje = "No existe una sesión activa."
            } else {
                val respuesta = RetrofitClient.academicoApi
                    .obtenerCatalogos("Bearer $token")

                asignaturas = respuesta.asignaturas
                objetivos = respuesta.objetivos
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMensaje = "No se pudieron cargar los catálogos."
        } finally {
            cargando = false
        }
    }

    // Mostrar solamente los OA de la asignatura elegida
    val objetivosDisponibles = objetivos.filter {
        it.idAsignatura == idAsignatura
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            "Crear unidad académica",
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
                "Selecciona una asignatura",
                style = MaterialTheme.typography.titleMedium
            )

            if (asignaturas.isEmpty()) {
                Text("No hay asignaturas registradas.")
            }

            asignaturas.forEach { asignatura ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RadioButton(
                        selected = idAsignatura ==
                                asignatura.idAsignatura,
                        onClick = {
                            idAsignatura = asignatura.idAsignatura
                            idOa = null
                            mensaje = null
                        }
                    )

                    Text(
                        text = asignatura.nombre,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "Objetivo de aprendizaje",
                style = MaterialTheme.typography.titleMedium
            )

            if (idAsignatura == null) {
                Text("Primero selecciona una asignatura.")
            } else if (objetivosDisponibles.isEmpty()) {
                Text("No hay objetivos para esta asignatura.")
            }

            objetivosDisponibles.forEach { objetivo ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RadioButton(
                        selected = idOa == objetivo.idOa,
                        onClick = { idOa = objetivo.idOa }
                    )

                    Column(
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Text(
                            objetivo.codigoOficial,
                            style = MaterialTheme.typography.titleSmall
                        )

                        objetivo.descripcion?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = titulo,
                onValueChange = {
                    if (it.length <= 150) titulo = it
                },
                label = { Text("Título de la unidad") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = descripcion,
                onValueChange = {
                    if (it.length <= 2000) descripcion = it
                },
                label = { Text("Descripción de la unidad") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(20.dp))

            Button(
                enabled = !guardando &&
                        idAsignatura != null &&
                        idOa != null &&
                        titulo.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val asignatura = idAsignatura
                    val objetivo = idOa
                    val token = SesionActual.token

                    if (
                        asignatura == null ||
                        objetivo == null ||
                        token.isNullOrBlank()
                    ) {
                        errorMensaje = "Completa los datos y verifica tu sesión."
                    } else {
                        scope.launch {
                            guardando = true
                            errorMensaje = null
                            mensaje = null

                            try {
                                val respuesta =
                                    RetrofitClient.academicoApi
                                        .crearUnidad(
                                            "Bearer $token",
                                            CrearUnidadRequest(
                                                idAsignatura = asignatura,
                                                idOa = objetivo,
                                                titulo = titulo.trim(),
                                                descripcion = descripcion.trim()
                                            )
                                        )

                                mensaje =
                                    "${respuesta.mensaje}. " +
                                            "ID: ${respuesta.unidad.idUnidad}. " +
                                            "Estado: ${respuesta.unidad.estado}"

                                titulo = ""
                                descripcion = ""
                                idOa = null

                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: HttpException) {
                                errorMensaje = when (e.code()) {
                                    400 -> "Revisa los datos ingresados."
                                    401 -> "Tu sesión no es válida."
                                    403 -> "No tienes permisos."
                                    409 -> "Ya existe una unidad con ese título."
                                    422 -> "El objetivo no pertenece a la asignatura."
                                    else -> "Error HTTP ${e.code()}"
                                }
                            } catch (e: IOException) {
                                errorMensaje =
                                    "No se pudo conectar con el servidor."
                            } catch (e: Exception) {
                                errorMensaje =
                                    "No se pudo crear la unidad."
                            } finally {
                                guardando = false
                            }
                        }
                    }
                }
            ) {
                Text(
                    if (guardando) "Guardando..."
                    else "Crear unidad"
                )
            }
        }

        mensaje?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                it,
                color = MaterialTheme.colorScheme.primary
            )
        }

        errorMensaje?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                it,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}