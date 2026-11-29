package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.*
import com.example.mpaz_pro_6.ui.theme.Paleta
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
                ?: throw IllegalStateException("Sesión no disponible")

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
        modifier = Modifier.fillMaxSize()
            .background(Paleta.Fondo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        EncabezadoInteriorMPAZ(
            navController,
            titulo = "Revisión UTP",
            descripcion = "Revisa contenidos y actividades, registra observaciones y autoriza el material.",
            rol = "UTP"
        )
        Spacer(Modifier.height(20.dp))

        SeccionInteriorMPAZ("Unidades pendientes", "Selecciona una unidad para consultar su material")

        if (cargando) {
            CircularProgressIndicator()
        } else if (pendientes.isEmpty()) {
            Text("No hay unidades pendientes de revisión.")
        }

        pendientes.forEach { unidad ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        unidad.asignatura,
                        style = MaterialTheme.typography.labelLarge,
                        color = Paleta.AzulOscuro
                    )

                    Text(
                        unidad.titulo,
                        style = MaterialTheme.typography.titleMedium
                    )

                    Spacer(Modifier.height(6.dp))
                    EtiquetaEstadoMPAZ(unidad.estado)
                    Spacer(Modifier.height(4.dp))
                    Text("Versión: ${unidad.version}", color = Paleta.TextoSuave)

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
                                        ?: throw IllegalStateException("Sesión no disponible")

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

            SeccionInteriorMPAZ("Detalle de revisión")
            Text(
                revision.unidad.titulo,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Paleta.Texto
            )
            Spacer(Modifier.height(8.dp))
            EtiquetaEstadoMPAZ(revision.unidad.estado)

            Spacer(Modifier.height(12.dp))

            revision.contenidos.forEach { contenido ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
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

            SeccionInteriorMPAZ("Actividades de la unidad")

            if (actividadesRevision.isEmpty()) {
                Text("Esta unidad no tiene actividades registradas.")
            }

            actividadesRevision.forEach { actividad ->

                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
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
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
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
            AvisoInteriorMPAZ(it, exito = true)
        }

        error?.let {
            Spacer(Modifier.height(12.dp))
            AvisoInteriorMPAZ(it, esError = true)
        }
    }
}