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

@Composable
fun PantallaAsignacionesServidor(navController: NavHostController, unidadId: Int = 0) {
    val scope = rememberCoroutineScope()
    var unidades by remember { mutableStateOf<List<UnidadPropiaApi>>(emptyList()) }
    var estudiantes by remember { mutableStateOf<List<EstudianteAsignableApi>>(emptyList()) }
    var asignados by remember { mutableStateOf<Map<Int, Set<Int>>>(emptyMap()) }
    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf("") }
    var errorMensaje by remember { mutableStateOf("") }

    suspend fun refrescar() {
        val token = SesionActual.token ?: error("Sesión no disponible")
        val auth = "Bearer $token"
        val lista = RetrofitClient.academicoApi
            .obtenerMisUnidades(auth).unidades
            .filter { it.estado == "AUTORIZADA" && (unidadId == 0 || it.idUnidad == unidadId) }
        val alumnos = RetrofitClient.academicoApi
            .obtenerEstudiantesAsignables(auth).estudiantes
        val mapa = mutableMapOf<Int, Set<Int>>()
        for (unidad in lista) {
            mapa[unidad.idUnidad] = RetrofitClient.academicoApi
                .obtenerAsignados(auth, unidad.idUnidad).asignados.toSet()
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
            errorMensaje = "No se pudieron cargar las asignaciones: " +
                    (e.message ?: "Error de conexión")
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
            titulo = "Asignaciones académicas",
            descripcion = "Decide qué estudiantes pueden consultar tus unidades autorizadas."
        )
        Spacer(Modifier.height(18.dp))
        SeccionInteriorMPAZ("Unidades autorizadas", "El acceso se administra por estudiante")

        BotonActualizarMPAZ(
            texto = "Actualizar lista",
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
                        errorMensaje = "Error al actualizar: ${e.message}"
                    } finally {
                        cargando = false
                    }
                }
            }
        )

        Spacer(Modifier.height(12.dp))
        if (cargando || procesando) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Paleta.Azul)
        }
        if (!cargando && unidades.isEmpty()) {
            AvisoInteriorMPAZ("No tienes unidades autorizadas para asignar.")
        }
        if (!cargando && estudiantes.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            AvisoInteriorMPAZ("No se encontraron estudiantes activos.")
        }
        Spacer(Modifier.height(8.dp))

        unidades.sortedBy { numeroUnidadMPAZ(it.titulo) }.forEach { unidad ->
            TarjetaInteriorMPAZ(Modifier.padding(bottom = 12.dp)) {
                Text(unidad.asignatura, color = Paleta.AzulOscuro,
                    style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(4.dp))
                Text(unidad.titulo, style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = Paleta.Texto)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EtiquetaEstadoMPAZ(unidad.estado)
                    Spacer(Modifier.width(8.dp))
                    val total = asignados[unidad.idUnidad]?.size ?: 0
                    Text(
                        if (total == 1) "1 estudiante asignado"
                        else "$total estudiantes asignados",
                        style = MaterialTheme.typography.bodySmall,
                        color = Paleta.TextoSuave
                    )
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = Paleta.Borde)
                Spacer(Modifier.height(6.dp))

                estudiantes.forEach { estudiante ->
                    val asignado = asignados[unidad.idUnidad]
                        ?.contains(estudiante.idEstudiante) == true
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(estudiante.nombre, color = Paleta.Texto,
                                fontWeight = FontWeight.Medium)
                            estudiante.cursoFicticio
                                ?.takeIf { it.isNotBlank() }
                                ?.let { Text(it, color = Paleta.TextoSuave,
                                    style = MaterialTheme.typography.bodySmall) }
                        }
                        if (asignado) {
                            OutlinedButton(
                                enabled = !cargando && !procesando,
                                onClick = {
                                    scope.launch {
                                        procesando = true
                                        errorMensaje = ""
                                        mensaje = ""
                                        try {
                                            val token = SesionActual.token
                                                ?: error("Sesión no disponible")
                                            val respuesta = RetrofitClient.academicoApi
                                                .quitarAsignacion(
                                                    "Bearer $token",
                                                    unidad.idUnidad,
                                                    estudiante.idEstudiante
                                                )
                                            mensaje = respuesta.mensaje
                                            refrescar()
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: HttpException) {
                                            errorMensaje = "No se completó la operación. HTTP ${e.code()}"
                                        } catch (e: Exception) {
                                            errorMensaje = "No se completó la operación: ${e.message}"
                                        } finally {
                                            procesando = false
                                        }
                                    }
                                }
                            ) { Text("Quitar") }
                        } else {
                            Button(
                                enabled = !cargando && !procesando,
                                onClick = {
                                    scope.launch {
                                        procesando = true
                                        errorMensaje = ""
                                        mensaje = ""
                                        try {
                                            val token = SesionActual.token
                                                ?: error("Sesión no disponible")
                                            val respuesta = RetrofitClient.academicoApi
                                                .asignarUnidad(
                                                    "Bearer $token",
                                                    unidad.idUnidad,
                                                    AsignarUnidadRequest(estudiante.idEstudiante)
                                                )
                                            mensaje = respuesta.mensaje
                                            refrescar()
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: HttpException) {
                                            errorMensaje = "No se completó la operación. HTTP ${e.code()}"
                                        } catch (e: Exception) {
                                            errorMensaje = "No se completó la operación: ${e.message}"
                                        } finally {
                                            procesando = false
                                        }
                                    }
                                }
                            ) { Text("Asignar") }
                        }
                    }
                }
            }
        }

        if (mensaje.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            AvisoInteriorMPAZ(mensaje, exito = true)
        }
        if (errorMensaje.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            AvisoInteriorMPAZ(errorMensaje, esError = true)
        }
    }
}