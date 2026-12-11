package com.example.mpaz_pro_6.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.InformePedagogicoApi
import com.example.mpaz_pro_6.ui.theme.Paleta
import com.example.mpaz_pro_6.viewmodel.InformesServidorViewModel

@Composable
fun PantallaListaInformes(
    navController: NavHostController,
    viewModel: InformesServidorViewModel = viewModel()
) {

    val estado by viewModel.uiState.collectAsState()

    val informe = estado.seleccionado

    var confirmarValidacion by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        viewModel.cargar()
    }

    BackHandler(enabled = informe != null) {
        viewModel.cerrarInforme()
    }

    if (confirmarValidacion && informe != null) {

        AlertDialog(

            onDismissRequest = {
                confirmarValidacion = false
            },

            title = {
                Text("Validar informe pedagógico")
            },

            text = {
                Text(
                    "¿Confirmas que revisaste los resultados " +
                            "y el informe de ${informe.estudiante}?"
                )
            },

            confirmButton = {

                TextButton(
                    onClick = {
                        confirmarValidacion = false
                        viewModel.validarInforme()
                    }
                ) {
                    Text("Validar")
                }
            },

            dismissButton = {

                TextButton(
                    onClick = {
                        confirmarValidacion = false
                    }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    key(informe?.idProgreso) {

        Column(

            modifier = Modifier
                .fillMaxSize()
                .background(Paleta.Fondo)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {

            if (informe == null) {

                EncabezadoInteriorMPAZ(
                    navController,
                    titulo = "Informes pedagógicos",
                    descripcion = "Consulta los resultados reales de tus estudiantes y valida sus informes.",
                    rol = "DOCENTE"
                )

            } else {

                Text(
                    "GESTIÓN DOCENTE",
                    style = MaterialTheme.typography.labelMedium,
                    color = Paleta.TextoSuave
                )

                Text(
                    "Informe pedagógico",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Paleta.Texto
                )

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    enabled = !estado.validando &&
                            !estado.cargando,

                    onClick = {
                        viewModel.cerrarInforme()
                    }
                ) {
                    Text("Volver a informes")
                }
            }

            Spacer(Modifier.height(16.dp))

            estado.error?.let {

                AvisoInteriorMPAZ(
                    it,
                    esError = true
                )

                Spacer(Modifier.height(12.dp))
            }

            estado.mensaje?.let {

                AvisoInteriorMPAZ(
                    it,
                    exito = true
                )

                Spacer(Modifier.height(12.dp))
            }

            if (estado.cargando) {

                CircularProgressIndicator(
                    color = Paleta.Azul
                )

                Spacer(Modifier.height(12.dp))
            }

            if (informe == null) {

                // LISTADO DE INFORMES

                val pendientes = estado.informes.count {
                    it.estado != "VALIDADO"
                }

                val validados = estado.informes.count {
                    it.estado == "VALIDADO"
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),

                    shape = RoundedCornerShape(16.dp),

                    colors = CardDefaults.cardColors(
                        containerColor = Paleta.AzulOscuro
                    )
                ) {

                    Column(
                        Modifier.padding(14.dp)
                    ) {

                        Text(
                            "Resumen de informes",
                            color = Color.White
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            cantidadMPAZ(estado.informes.size, "informe", "informes"),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme
                                .typography.headlineMedium
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "${cantidadMPAZ(pendientes, "pendiente", "pendientes")} · ${cantidadMPAZ(validados, "validado", "validados")}",
                            color = Color.White
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                BotonActualizarMPAZ(
                    texto = "Actualizar informes",
                    enabled = !estado.cargando,
                    onClick = {
                        viewModel.cargar()
                    }
                )

                Spacer(Modifier.height(16.dp))

                if (
                    !estado.cargando &&
                    estado.error == null &&
                    estado.informes.isEmpty()
                ) {

                    AvisoInteriorMPAZ(
                        "Todavía no existen resultados de tus estudiantes."
                    )
                }

                estado.informes.forEach { item ->

                    TarjetaInteriorMPAZ(
                        modifier = Modifier.padding(
                            bottom = 12.dp
                        )
                    ) {

                        Text(
                            item.asignatura,
                            color = Paleta.AzulOscuro,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            item.unidad,
                            style = MaterialTheme
                                .typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Paleta.Texto
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            item.estudiante,
                            color = Paleta.Texto
                        )

                        Text(
                            item.curso ?: "Sin curso registrado",
                            color = Paleta.TextoSuave
                        )

                        Spacer(Modifier.height(10.dp))

                        EstadoInformeServidor(item.estado)

                        Spacer(Modifier.height(12.dp))

                        BarraRendimientoServidor(
                            nombre = "Rendimiento general",
                            porcentaje = item.rendimiento
                        )

                        Spacer(Modifier.height(12.dp))

                        Button(
                            modifier = Modifier.fillMaxWidth(),

                            enabled = !estado.cargando,

                            colors = ButtonDefaults.buttonColors(
                                containerColor = Paleta.Azul
                            ),

                            onClick = {
                                viewModel.abrirInforme(
                                    item.idUnidad,
                                    item.idEstudiante
                                )
                            }
                        ) {

                            Text("Consultar informe")
                        }
                    }
                }

            } else {

                // DETALLE DEL INFORME

                TarjetaInteriorMPAZ {

                    Text(
                        informe.asignatura,
                        color = Paleta.AzulOscuro,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        informe.unidad,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Paleta.Texto
                    )

                    Spacer(Modifier.height(14.dp))

                    Text(
                        "Estudiante: ${informe.estudiante}"
                    )

                    Text(
                        "Curso: ${informe.curso ?: "Sin registro"}"
                    )

                    Text(
                        "Fecha: ${fechaVisibleMPAZ(informe.fechaGeneracion)}"
                    )

                    Spacer(Modifier.height(12.dp))

                    EstadoInformeServidor(informe.estado)

                    informe.fechaValidacion?.let {

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "Validado: ${fechaVisibleMPAZ(it)}",
                            color = Paleta.VerdeOscuro
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // RENDIMIENTO GENERAL

                Card(
                    modifier = Modifier.fillMaxWidth(),

                    colors = CardDefaults.cardColors(
                        containerColor = Paleta.AzulOscuro
                    ),

                    shape = RoundedCornerShape(16.dp)
                ) {

                    Column(
                        Modifier.padding(20.dp)
                    ) {

                        Text(
                            "Rendimiento general",
                            color = Color.White
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            "${informe.rendimiento.toInt()}%",

                            style = MaterialTheme
                                .typography.displayMedium,

                            fontWeight = FontWeight.Bold,

                            color = Color.White
                        )

                        LinearProgressIndicator(

                            progress = {
                                (informe.rendimiento / 100.0)
                                    .toFloat()
                                    .coerceIn(0f, 1f)
                            },

                            modifier = Modifier.fillMaxWidth(),

                            color = Paleta.Ambar,

                            trackColor =
                                Color.White.copy(alpha = 0.25f)
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            "${informe.respuestasCorrectas} de " +
                                    "${informe.totalPreguntas} respuestas correctas",

                            color = Color.White
                        )

                        Text(
                            "${informe.actividadesRealizadas} de " +
                                    "${informe.totalActividades} actividades realizadas",

                            color = Color.White
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                SeccionInteriorMPAZ(
                    "Rendimiento por actividad",
                    "Último intento realizado en cada actividad."
                )

                informe.actividades.forEach { actividad ->

                    TarjetaInteriorMPAZ(
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {

                        BarraRendimientoServidor(
                            actividad.titulo,
                            actividad.porcentaje
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "${actividad.respuestasCorrectas} de " +
                                    "${actividad.totalPreguntas} respuestas correctas",

                            color = Paleta.TextoSuave
                        )

                        Text(
                            "Intento: ${actividad.numeroIntento}",

                            color = Paleta.TextoSuave
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                SeccionInteriorMPAZ(
                    "Objetivos de aprendizaje",
                    "Rendimiento obtenido en cada OA."
                )

                informe.objetivos.forEach { objetivo ->

                    TarjetaInteriorMPAZ(
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {

                        BarraRendimientoServidor(
                            objetivo.objetivo,
                            objetivo.porcentaje
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            "${objetivo.respuestasCorrectas} de " +
                                    "${objetivo.totalPreguntas} respuestas correctas",

                            color = Paleta.TextoSuave
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                SeccionInteriorMPAZ("Fortalezas")

                TarjetaInteriorMPAZ {

                    if (informe.fortalezas.isEmpty()) {

                        Text(
                            "Todavía no se identifican objetivos con un logro del 70% o superior."
                        )

                    } else {

                        informe.fortalezas.forEach {

                            Text(
                                "• $it",
                                color = Paleta.VerdeOscuro
                            )

                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                SeccionInteriorMPAZ(
                    "Aspectos por reforzar"
                )

                TarjetaInteriorMPAZ {

                    if (informe.aspectosRefuerzo.isEmpty()) {

                        Text(
                            "No se identificaron objetivos evaluados con logro inferior al 70%."
                        )

                    } else {

                        informe.aspectosRefuerzo.forEach {

                            Text(
                                "• $it",
                                color = Paleta.AmbarOscuro
                            )

                            Spacer(Modifier.height(6.dp))
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                AvisoInteriorMPAZ(
                    "Informe generado mediante reglas a partir de los resultados registrados. No constituye un diagnóstico."
                )

                Spacer(Modifier.height(16.dp))

                // VALIDACION DOCENTE

                Button(

                    enabled =
                        informe.estado != "VALIDADO" &&
                                !estado.validando &&
                                !estado.cargando,

                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),

                    shape = RoundedCornerShape(12.dp),

                    colors = ButtonDefaults.buttonColors(
                        containerColor = Paleta.Azul
                    ),

                    onClick = {
                        confirmarValidacion = true
                    }
                ) {

                    Text(

                        when {

                            estado.validando ->
                                "Validando informe..."

                            informe.estado == "VALIDADO" ->
                                "Informe validado"

                            else ->
                                "Validar informe pedagógico"
                        }
                    )
                }

                Spacer(Modifier.height(10.dp))

                BotonActualizarMPAZ(

                    texto = "Actualizar resultados",

                    enabled = !estado.cargando &&
                            !estado.validando,

                    onClick = {

                        viewModel.abrirInforme(
                            informe.idUnidad,
                            informe.idEstudiante
                        )
                    }
                )

                Spacer(Modifier.height(10.dp))

                BotonDescargarInformeServidor(
                    informe = informe,
                    habilitado = !estado.cargando &&
                            !estado.validando &&
                            estado.error == null
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun EstadoInformeServidor(
    estado: String
) {

    val validado = estado == "VALIDADO"

    Surface(

        color = if (validado)
            Paleta.VerdeClaro
        else
            Paleta.AmbarClaro,

        shape = RoundedCornerShape(10.dp)
    ) {

        Text(

            if (validado)
                "VALIDADO"
            else
                "PENDIENTE DE VALIDACIÓN",

            modifier = Modifier.padding(
                horizontal = 12.dp,
                vertical = 7.dp
            ),

            color = if (validado)
                Paleta.VerdeOscuro
            else
                Paleta.AmbarOscuro,

            fontWeight = FontWeight.Bold,

            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun BarraRendimientoServidor(
    nombre: String,
    porcentaje: Double
) {

    val color = when {

        porcentaje >= 70 ->
            Paleta.VerdeOscuro

        porcentaje >= 50 ->
            Paleta.AmbarOscuro

        else ->
            Paleta.RojoOscuro
    }

    Text(
        nombre,
        color = Paleta.Texto,
        fontWeight = FontWeight.Medium
    )

    Spacer(Modifier.height(6.dp))

    Text(
        "${porcentaje.toInt()}%",
        color = color,
        fontWeight = FontWeight.Bold
    )

    Spacer(Modifier.height(6.dp))

    LinearProgressIndicator(

        progress = {
            (porcentaje / 100.0)
                .toFloat()
                .coerceIn(0f, 1f)
        },

        modifier = Modifier.fillMaxWidth(),

        color = color,

        trackColor = Paleta.Borde
    )
}