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

@Composable
fun PantallaRevisionUtpServidor(
    navController: NavHostController
) {
    val scope = rememberCoroutineScope()

    var pendientes by remember {
        mutableStateOf<List<UnidadPendienteApi>>(emptyList())
    }

    var detalle by remember {
        mutableStateOf<DetalleRevisionResponse?>(null)
    }

    var actividadesRevision by remember {
        mutableStateOf<List<ActividadAcademicaApi>>(emptyList())
    }

    var observacion by rememberSaveable {
        mutableStateOf("")
    }

    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    // Consultar unidades pendientes
    LaunchedEffect(Unit) {
        try {
            val token = SesionActual.token
                ?: error("Sesión no disponible")

            pendientes = RetrofitClient.academicoApi
                .obtenerPendientesUtp("Bearer $token")
                .unidades

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "No se pudieron cargar las unidades pendientes."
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
            "Revisión UTP - Servidor",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(12.dp))

        OutlinedButton(
            onClick = { navController.popBackStack() }
        ) {
            Text("Volver")
        }

        Spacer(Modifier.height(20.dp))

        Text(
            "Unidades pendientes",
            style = MaterialTheme.typography.titleMedium
        )

        if (cargando) {
            CircularProgressIndicator()
        } else if (pendientes.isEmpty()) {
            Text("No hay unidades pendientes de revisión.")
        }

        pendientes.forEach { unidad ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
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
                    Text("Versión: ${unidad.version}")

                    Spacer(Modifier.height(8.dp))

                    Button(
                        enabled = !procesando,
                        onClick = {
                            scope.launch {
                                procesando = true
                                error = null
                                mensaje = null

                                try {
                                    val token = SesionActual.token
                                        ?: error("Sesión no disponible")

                                    detalle = null
                                    actividadesRevision = emptyList()

                                    val nuevoDetalle = RetrofitClient.academicoApi
                                        .obtenerDetalleUtp(
                                            "Bearer $token",
                                            unidad.idUnidad
                                        )

                                    val nuevasActividades = RetrofitClient.academicoApi
                                        .obtenerActividadesUtp(
                                            "Bearer $token",
                                            unidad.idUnidad
                                        )
                                        .actividades

                                    detalle = nuevoDetalle
                                    actividadesRevision = nuevasActividades
                                    observacion = ""

                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    error = "No se pudo consultar la unidad."
                                } finally {
                                    procesando = false
                                }
                            }
                        }
                    ) {
                        Text("Revisar contenidos")
                    }
                }
            }
        }

        detalle?.let { revision ->
            Spacer(Modifier.height(16.dp))

            HorizontalDivider()

            Spacer(Modifier.height(16.dp))

            Text(
                revision.unidad.titulo,
                style = MaterialTheme.typography.titleLarge
            )

            Text("Estado: ${revision.unidad.estado}")

            Spacer(Modifier.height(12.dp))

            revision.contenidos.forEach { contenido ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            contenido.titulo,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Spacer(Modifier.height(8.dp))
                        Text(contenido.explicacion)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                "Actividades de la unidad",
                style = MaterialTheme.typography.titleMedium
            )

            if (actividadesRevision.isEmpty()) {
                Text("Esta unidad no tiene actividades registradas.")
            }

            actividadesRevision.forEach { actividad ->

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {

                        Text(
                            actividad.titulo,
                            style = MaterialTheme.typography.titleMedium
                        )

                        Text(actividad.instrucciones)

                        Text(
                            "Máximo de intentos: ${actividad.maxIntentos}"
                        )

                        actividad.preguntas.forEachIndexed {
                                indice, pregunta ->

                            Spacer(Modifier.height(8.dp))

                            Text("${indice + 1}. ${pregunta.enunciado}")

                            Text(
                                "OA: ${pregunta.objetivo} · " +
                                        "Dificultad: ${pregunta.dificultad}"
                            )

                            pregunta.alternativas.forEach { alternativa ->

                                val correcta = alternativa.esCorrecta == 1

                                Text(
                                    "${alternativa.orden}. " +
                                            alternativa.texto +
                                            if (correcta) " ✓ Correcta" else ""
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = observacion,
                onValueChange = {
                    if (it.length <= 2000) observacion = it
                },
                label = { Text("Observación UTP") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))

            // Enviar decisión al backend
            fun enviarDecision(resultado: String) {
                val token = SesionActual.token

                if (token.isNullOrBlank()) {
                    error = "Sesión no disponible."
                    return
                }

                scope.launch {
                    procesando = true
                    error = null
                    mensaje = null

                    try {
                        val respuesta = RetrofitClient.academicoApi
                            .registrarDecisionUtp(
                                "Bearer $token",
                                revision.unidad.idUnidad,
                                DecisionUtpRequest(
                                    resultado = resultado,
                                    observacion = observacion.trim()
                                )
                            )

                        mensaje =
                            "${respuesta.mensaje}. Estado: ${respuesta.estado}"

                        pendientes = pendientes.filterNot {
                            it.idUnidad == revision.unidad.idUnidad
                        }

                        detalle = null
                        actividadesRevision = emptyList()
                        observacion = ""

                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = "No se pudo registrar la decisión."
                    } finally {
                        procesando = false
                    }
                }
            }

            Button(
                enabled = !procesando,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    enviarDecision("AUTORIZADA")
                }
            ) {
                Text("Autorizar unidad")
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                enabled = !procesando &&
                        observacion.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    enviarDecision("RECHAZADA")
                }
            ) {
                Text("Rechazar unidad")
            }
        }

        if (procesando) {
            Spacer(Modifier.height(12.dp))
            CircularProgressIndicator()
        }

        mensaje?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                it,
                color = MaterialTheme.colorScheme.primary
            )
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                it,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}