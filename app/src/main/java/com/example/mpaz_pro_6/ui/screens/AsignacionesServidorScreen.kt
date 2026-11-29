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

@Composable
fun PantallaAsignacionesServidor(
    navController: NavHostController
) {
    val scope = rememberCoroutineScope()

    var unidades by remember {
        mutableStateOf<List<UnidadPropiaApi>>(emptyList())
    }

    var estudiantes by remember {
        mutableStateOf<List<EstudianteAsignableApi>>(emptyList())
    }

    var asignados by remember {
        mutableStateOf<Map<Int, Set<Int>>>(emptyMap())
    }

    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf("") }
    var errorMensaje by remember { mutableStateOf("") }

    suspend fun refrescar() {
        val token = SesionActual.token
            ?: error("Sesión no disponible")

        val auth = "Bearer $token"

        val lista = RetrofitClient.academicoApi
            .obtenerMisUnidades(auth)
            .unidades
            .filter { it.estado == "AUTORIZADA" }

        val alumnos = RetrofitClient.academicoApi
            .obtenerEstudiantesAsignables(auth)
            .estudiantes

        val mapa = mutableMapOf<Int, Set<Int>>()

        for (unidad in lista) {
            mapa[unidad.idUnidad] =
                RetrofitClient.academicoApi
                    .obtenerAsignados(
                        auth,
                        unidad.idUnidad
                    )
                    .asignados
                    .toSet()
        }

        unidades = lista
        estudiantes = alumnos
        asignados = mapa
    }

    LaunchedEffect(Unit) {
        try {
            refrescar()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMensaje =
                "No se pudieron cargar las asignaciones: " +
                        (e.message ?: "Error de conexión")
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
            "Asignar unidades a estudiantes",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { navController.popBackStack() }
        ) {
            Text("Volver")
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            enabled = !cargando && !procesando,
            onClick = {
                scope.launch {
                    cargando = true
                    errorMensaje = ""
                    mensaje = ""

                    try {
                        refrescar()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        errorMensaje =
                            "Error al actualizar: ${e.message}"
                    } finally {
                        cargando = false
                    }
                }
            }
        ) {
            Text("Actualizar lista")
        }

        Spacer(Modifier.height(12.dp))

        Text(
            "Solo pueden asignarse unidades " +
                    "autorizadas por UTP."
        )

        Spacer(Modifier.height(16.dp))

        if (cargando || procesando) {
            CircularProgressIndicator()
        }

        if (!cargando && unidades.isEmpty()) {
            Text(
                "No tienes unidades autorizadas " +
                        "para asignar."
            )
        }

        if (!cargando && estudiantes.isEmpty()) {
            Text("No se encontraron estudiantes activos.")
        }

        unidades.forEach { unidad ->

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(Modifier.padding(16.dp)) {

                    Text(
                        unidad.asignatura,
                        style = MaterialTheme.typography.labelLarge
                    )

                    Text(
                        unidad.titulo,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Text("Estado: ${unidad.estado}")

                    Spacer(Modifier.height(8.dp))

                    estudiantes.forEach { estudiante ->

                        val asignado = asignados[unidad.idUnidad]
                            ?.contains(estudiante.idEstudiante) == true

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(estudiante.nombre)

                                estudiante.cursoFicticio
                                    ?.takeIf { it.isNotBlank() }
                                    ?.let {
                                        Text(
                                            it,
                                            style = MaterialTheme
                                                .typography.bodySmall
                                        )
                                    }
                            }

                            OutlinedButton(
                                enabled = !cargando && !procesando,
                                onClick = {
                                    scope.launch {

                                        procesando = true
                                        errorMensaje = ""
                                        mensaje = ""

                                        try {
                                            val token =
                                                SesionActual.token
                                                    ?: error(
                                                        "Sesión no disponible"
                                                    )

                                            val auth = "Bearer $token"

                                            val respuesta = if (asignado) {
                                                RetrofitClient.academicoApi
                                                    .quitarAsignacion(
                                                        auth,
                                                        unidad.idUnidad,
                                                        estudiante.idEstudiante
                                                    )
                                            } else {
                                                RetrofitClient.academicoApi
                                                    .asignarUnidad(
                                                        auth,
                                                        unidad.idUnidad,
                                                        AsignarUnidadRequest(
                                                            estudiante.idEstudiante
                                                        )
                                                    )
                                            }

                                            mensaje = respuesta.mensaje
                                            refrescar()

                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: HttpException) {
                                            errorMensaje =
                                                "No se completó la operación. " +
                                                        "HTTP ${e.code()}"
                                        } catch (e: Exception) {
                                            errorMensaje =
                                                "No se completó la operación: " +
                                                        "${e.message}"
                                        } finally {
                                            procesando = false
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    if (asignado) "Quitar"
                                    else "Asignar"
                                )
                            }
                        }
                    }
                }
            }
        }

        if (mensaje.isNotBlank()) {
            Text(
                mensaje,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (errorMensaje.isNotBlank()) {
            Text(
                errorMensaje,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}