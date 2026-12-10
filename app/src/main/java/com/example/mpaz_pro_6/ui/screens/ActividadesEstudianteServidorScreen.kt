package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.ui.theme.Paleta
import com.example.mpaz_pro_6.viewmodel.ActividadesEstudianteViewModel

@Composable
fun PantallaActividadesEstudiante(

    navController: NavHostController,
    actividadId: Int = 0,

    viewModel: ActividadesEstudianteViewModel =
        viewModel()
) {

    val estado by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {

        viewModel.cargar()
    }

    var aperturaAutomatica by androidx.compose.runtime.saveable.rememberSaveable(actividadId) { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(estado.cargando, estado.actividades, actividadId) {
        if (!aperturaAutomatica && actividadId > 0 && !estado.cargando && estado.actividades.any { it.idActividad == actividadId }) {
            aperturaAutomatica = true
            viewModel.abrirActividad(actividadId)
        }
    }

    val actividad =
        estado.actividadSeleccionada

    val resultado =
        estado.resultado

    val historial =
        estado.historial

    val intentosRestantes =
        resultado?.intentosRestantes
            ?: historial?.intentosRestantes

    val verde = Color(0xFF2E7D32)
    val rojo = Color(0xFFC62828)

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

            titulo = actividad?.titulo
                ?: "Mis actividades asignadas",

            descripcion =
                if (actividad == null)
                    "Actividades autorizadas y asignadas a tu usuario."
                else
                    actividad.instrucciones,

            rol = "ESTUDIANTE"
        )

        Spacer(Modifier.height(16.dp))

        // Mostrar errores
        estado.error?.let {

            AvisoInteriorMPAZ(
                it,
                esError = true
            )

            Spacer(Modifier.height(12.dp))
        }

        if (actividad == null) {

            // LISTADO DE ACTIVIDADES

            BotonActualizarMPAZ(

                texto = "Actualizar actividades",

                enabled = !estado.cargando,

                onClick = {
                    viewModel.cargar()
                }
            )

            Spacer(Modifier.height(16.dp))

            when {

                estado.cargando -> {

                    CircularProgressIndicator(
                        color = Paleta.Azul
                    )
                }

                estado.actividades.isEmpty() &&
                        estado.error == null -> {

                    AvisoInteriorMPAZ(
                        "No hay actividades disponibles."
                    )
                }

                else -> {

                    estado.actividades.forEach { item ->

                        Card(

                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),

                            shape = RoundedCornerShape(16.dp),

                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            ),

                            elevation =
                                CardDefaults.cardElevation(
                                    defaultElevation = 1.dp
                                )
                        ) {

                            Column(
                                Modifier.padding(16.dp)
                            ) {

                                Text(
                                    item.asignatura,
                                    color = Paleta.AzulOscuro,
                                    style = MaterialTheme
                                        .typography.labelLarge
                                )

                                Spacer(Modifier.height(6.dp))

                                Text(
                                    item.titulo,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme
                                        .typography.titleMedium,
                                    color = Paleta.Texto
                                )

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    "Unidad: ${item.unidad}",
                                    color = Paleta.TextoSuave
                                )

                                Text(
                                    "Preguntas: ${item.preguntas.size}",
                                    color = Paleta.TextoSuave
                                )

                                Text(
                                    "Máximo de intentos: ${item.maxIntentos}",
                                    color = Paleta.TextoSuave
                                )

                                Spacer(Modifier.height(12.dp))

                                Button(

                                    onClick = {

                                        viewModel.abrirActividad(
                                            item.idActividad
                                        )
                                    },

                                    enabled = !estado.cargando,

                                    modifier =
                                        Modifier.fillMaxWidth(),

                                    colors =
                                        ButtonDefaults.buttonColors(
                                            containerColor =
                                                Paleta.Azul
                                        )
                                ) {

                                    Text("Abrir actividad")
                                }
                            }
                        }
                    }
                }
            }

        } else {

            // RESOLUCION DE ACTIVIDADES

            OutlinedButton(

                enabled =
                    !estado.enviando &&
                            !estado.cargandoHistorial,

                onClick = {
                    viewModel.cerrarActividad()
                },

                modifier = Modifier.fillMaxWidth()
            ) {

                Text("Volver a mis actividades")
            }

            Spacer(Modifier.height(16.dp))

            if (estado.cargandoHistorial) {

                CircularProgressIndicator(
                    color = Paleta.Azul
                )

                Text("Consultando intentos...")

            } else if (historial == null && resultado == null) {

                Button(

                    onClick = {

                        viewModel.abrirActividad(
                            actividad.idActividad
                        )
                    },

                    modifier = Modifier.fillMaxWidth()
                ) {

                    Text("Actualizar intentos")
                }

            } else {

                // INFORMACION DE INTENTOS

                Card(

                    modifier = Modifier.fillMaxWidth(),

                    colors = CardDefaults.cardColors(
                        containerColor = Paleta.AzulClaro
                    ),

                    shape = RoundedCornerShape(16.dp)
                ) {

                    Column(
                        Modifier.padding(16.dp)
                    ) {

                        Text(
                            "Intentos restantes",
                            color = Paleta.AzulOscuro,
                            fontWeight = FontWeight.Bold
                        )

                        Text(

                            "${intentosRestantes ?: 0} de " +
                                    "${resultado?.maxIntentos ?: historial?.maxIntentos ?: actividad.maxIntentos}",

                            style = MaterialTheme
                                .typography.headlineMedium,

                            color = Paleta.AzulOscuro
                        )

                        if (resultado == null) {

                            historial?.intentos
                                ?.lastOrNull()
                                ?.let { ultimo ->

                                    Spacer(
                                        Modifier.height(8.dp)
                                    )

                                    Text(
                                        "Último resultado: ${ultimo.porcentaje.toInt()}%",
                                        color = Paleta.AzulOscuro
                                    )
                                }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // RESULTADO DEVUELTO POR EL SERVIDOR

                if (resultado != null) {

                    Card(

                        modifier = Modifier.fillMaxWidth(),

                        shape = RoundedCornerShape(16.dp),

                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {

                        Column(

                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),

                            horizontalAlignment =
                                Alignment.CenterHorizontally
                        ) {

                            Text(
                                "Actividad completada",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme
                                    .typography.titleLarge
                            )

                            Spacer(Modifier.height(12.dp))

                            Text(
                                "${resultado.porcentaje.toInt()}%",

                                color =
                                    if (resultado.porcentaje >= 70)
                                        verde
                                    else
                                        Paleta.AzulOscuro,

                                style = MaterialTheme
                                    .typography.displayMedium,

                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                "${resultado.respuestasCorrectas} de " +
                                        "${resultado.totalPreguntas} respuestas correctas"
                            )

                            Text(
                                "Intento número ${resultado.numeroIntento}"
                            )

                            Spacer(Modifier.height(12.dp))

                            AvisoInteriorMPAZ(
                                "Resultado guardado correctamente.",
                                exito = true
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                }

                if (
                    (intentosRestantes ?: 0) == 0 &&
                    resultado == null
                ) {

                    AvisoInteriorMPAZ(
                        "Has alcanzado el máximo de intentos.",
                        esError = true
                    )

                } else {

                    // PREGUNTAS Y ALTERNATIVAS

                    actividad.preguntas.forEachIndexed {
                            indice, pregunta ->

                        val respuestaCorregida =
                            resultado?.respuestas?.find {

                                it.idPregunta ==
                                        pregunta.idPregunta
                            }

                        Card(

                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),

                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            ),

                            shape = RoundedCornerShape(16.dp)
                        ) {

                            Column(
                                Modifier.padding(16.dp)
                            ) {

                                Text(

                                    "Pregunta ${indice + 1}",

                                    color = Paleta.AzulOscuro,

                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(Modifier.height(8.dp))

                                Text(
                                    pregunta.enunciado,
                                    color = Paleta.Texto,

                                    style = MaterialTheme
                                        .typography.titleMedium
                                )

                                Spacer(Modifier.height(6.dp))

                                Text(
                                    "OA: ${pregunta.objetivo}",

                                    color = Paleta.TextoSuave,

                                    style = MaterialTheme
                                        .typography.bodySmall
                                )

                                Spacer(Modifier.height(8.dp))

                                pregunta.alternativas.forEach {
                                        alternativa ->

                                    val seleccionada =
                                        estado.respuestas[
                                            pregunta.idPregunta
                                        ] == alternativa.idAlternativa

                                    val colorFondo = when {

                                        seleccionada &&
                                                respuestaCorregida
                                                    ?.esCorrecta == true ->
                                            Color(0xFFE8F5E9)

                                        seleccionada &&
                                                respuestaCorregida
                                                    ?.esCorrecta == false ->
                                            Color(0xFFFFEBEE)

                                        seleccionada ->
                                            Paleta.AzulClaro

                                        else ->
                                            Color(0xFFF7F8FA)
                                    }

                                    Row(

                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .background(
                                                colorFondo,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(6.dp),

                                        verticalAlignment =
                                            Alignment.CenterVertically
                                    ) {

                                        RadioButton(

                                            selected = seleccionada,

                                            enabled =
                                                !estado.enviando &&
                                                        resultado == null &&
                                                        (intentosRestantes ?: 0) > 0,

                                            onClick = {

                                                viewModel
                                                    .seleccionarRespuesta(

                                                        pregunta.idPregunta,

                                                        alternativa.idAlternativa
                                                    )
                                            }
                                        )

                                        Text(

                                            alternativa.texto,

                                            modifier =
                                                Modifier.weight(1f),

                                            color = Paleta.Texto
                                        )
                                    }
                                }

                                respuestaCorregida?.let {

                                    Spacer(
                                        Modifier.height(10.dp)
                                    )

                                    Text(

                                        if (it.esCorrecta)
                                            "Respuesta correcta"
                                        else
                                            "Respuesta incorrecta",

                                        color =
                                            if (it.esCorrecta)
                                                verde
                                            else
                                                rojo,

                                        fontWeight =
                                            FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // ENVIAR ACTIVIDAD

                    if (resultado == null) {

                        Text(

                            "${estado.respuestas.size} de " +
                                    "${actividad.preguntas.size} preguntas respondidas",

                            color = Paleta.TextoSuave
                        )

                        Spacer(Modifier.height(12.dp))

                        Button(

                            enabled =
                                !estado.enviando &&
                                        (intentosRestantes ?: 0) > 0 &&
                                        actividad.preguntas.isNotEmpty() &&
                                        estado.respuestas.size ==
                                        actividad.preguntas.size,

                            onClick = {

                                viewModel.enviarRespuestas()
                            },

                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),

                            shape = RoundedCornerShape(14.dp),

                            colors = ButtonDefaults.buttonColors(
                                containerColor = Paleta.Azul
                            )
                        ) {

                            Text(

                                if (estado.enviando)
                                    "Enviando respuestas..."
                                else
                                    "Finalizar actividad"
                            )
                        }

                    } else if (
                        (intentosRestantes ?: 0) > 0
                    ) {

                        Button(

                            onClick = {

                                viewModel.abrirActividad(
                                    actividad.idActividad
                                )
                            },

                            modifier = Modifier.fillMaxWidth(),

                            colors = ButtonDefaults.buttonColors(
                                containerColor = Paleta.Azul
                            )
                        ) {

                            Text("Realizar otro intento")
                        }

                    } else {

                        AvisoInteriorMPAZ(
                            "No tienes más intentos disponibles."
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}