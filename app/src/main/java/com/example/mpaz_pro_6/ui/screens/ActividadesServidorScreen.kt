package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.*
import com.example.mpaz_pro_6.ui.theme.Paleta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private data class PreguntaFormulario(
    val enunciado: String = "",
    val alternativas: List<String> = listOf("", "", ""),
    val correcta: Int = 0,
    val dificultad: String = "BASICA"
)

@Composable
fun PantallaActividadesDocente(
    navController: NavHostController
) {
    val scope = rememberCoroutineScope()

    var opciones by remember {
        mutableStateOf<List<OpcionActividadApi>>(emptyList())
    }

    var existentes by remember {
        mutableStateOf<List<ActividadAcademicaApi>>(emptyList())
    }

    var opcionSeleccionada by remember {
        mutableIntStateOf(0)
    }

    var titulo by remember { mutableStateOf("") }

    var instrucciones by remember {
        mutableStateOf(
            "Responde cada pregunta seleccionando una alternativa."
        )
    }

    var maxIntentos by remember { mutableStateOf("3") }

    var preguntas by remember {
        mutableStateOf(listOf(PreguntaFormulario()))
    }

    var procesando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf("") }
    var errorMensaje by remember { mutableStateOf("") }

    suspend fun recargar() {
        val token = SesionActual.token
            ?: error("Sesión no disponible")

        val auth = "Bearer $token"

        opciones = RetrofitClient.academicoApi
            .obtenerOpcionesActividades(auth)
            .opciones

        existentes = RetrofitClient.academicoApi
            .obtenerMisActividades(auth)
            .actividades

        if (opciones.none {
                it.idUnidad == opcionSeleccionada
            }) {
            opcionSeleccionada =
                opciones.firstOrNull()?.idUnidad ?: 0
        }
    }

    LaunchedEffect(Unit) {
        procesando = true
        try {
            recargar()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMensaje =
                "No se pudieron cargar las actividades: ${e.message}"
        } finally {
            procesando = false
        }
    }

    val opcion = opciones.firstOrNull {
        it.idUnidad == opcionSeleccionada
    }

    Column(
        Modifier.fillMaxSize()
            .background(Paleta.Fondo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        EncabezadoInteriorMPAZ(
            navController,
            titulo = "Actividades educativas",
            descripcion = "Crea preguntas y alternativas para tus unidades. UTP revisará el material antes de autorizarlo."
        )
        Spacer(Modifier.height(16.dp))

        BotonActualizarMPAZ(
            texto = "Actualizar lista",
            enabled = !procesando,
            onClick = {
                scope.launch {
                    procesando = true
                    mensaje = ""
                    errorMensaje = ""

                    try {
                        recargar()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        errorMensaje =
                            "Error al actualizar: ${e.message}"
                    } finally {
                        procesando = false
                    }
                }
            }
        )

        if (procesando) CircularProgressIndicator()

        Spacer(Modifier.height(12.dp))

        SeccionInteriorMPAZ("Actividades guardadas", "Puedes eliminar las actividades de unidades en borrador")

        if (!procesando && existentes.isEmpty()) {
            AvisoInteriorMPAZ("Todavía no tienes actividades creadas.")
        }

        existentes.forEach { actividad ->

            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(16.dp)) {

                    Text(
                        actividad.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Paleta.Texto
                    )

                    Spacer(Modifier.height(6.dp))
                    Text(actividad.unidad, color = Paleta.TextoSuave)
                    Spacer(Modifier.height(6.dp))
                    EtiquetaEstadoMPAZ(actividad.estadoUnidad)

                    Text(
                        "Preguntas: ${actividad.preguntas.size} " +
                                "· Intentos: ${actividad.maxIntentos}"
                    )

                    if (actividad.estadoUnidad == "BORRADOR") {
                        OutlinedButton(
                            enabled = !procesando,
                            onClick = {
                                scope.launch {
                                    procesando = true
                                    mensaje = ""
                                    errorMensaje = ""

                                    try {
                                        val token = SesionActual.token
                                            ?: error("Sesión no disponible")

                                        val respuesta =
                                            RetrofitClient.academicoApi
                                                .eliminarActividad(
                                                    "Bearer $token",
                                                    actividad.idActividad
                                                )

                                        mensaje = respuesta.mensaje
                                        recargar()

                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        errorMensaje =
                                            "No se pudo eliminar: ${e.message}"
                                    } finally {
                                        procesando = false
                                    }
                                }
                            }
                        ) {
                            Text("Eliminar actividad")
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            Modifier.padding(vertical = 16.dp)
        )

        SeccionInteriorMPAZ(
            "Crear nueva actividad",
            "Solo las unidades en borrador permiten agregar preguntas."
        )

        Spacer(Modifier.height(8.dp))

        if (!procesando && opciones.isEmpty()) {
            AvisoInteriorMPAZ(
                "No tienes unidades en borrador. Si UTP rechazó una, " +
                        "inicia primero su corrección."
            )
        }

        opciones.distinctBy { it.idUnidad }.forEach { unidad ->

            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .background(Color.White, RoundedCornerShape(12.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RadioButton(
                    selected =
                        opcionSeleccionada == unidad.idUnidad,
                    onClick = {
                        opcionSeleccionada = unidad.idUnidad
                    }
                )

                Column {
                    Text(unidad.unidad)

                    Text(
                        "${unidad.asignatura} · OA: ${unidad.objetivo}"
                    )
                }
            }
        }

        if (opcion != null) {

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = titulo,
                onValueChange = {
                    titulo = it.take(150)
                },
                label = {
                    Text("Título de la actividad")
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = instrucciones,
                onValueChange = {
                    instrucciones = it.take(2000)
                },
                label = {
                    Text("Instrucciones")
                },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            OutlinedTextField(
                value = maxIntentos,
                onValueChange = {
                    maxIntentos =
                        it.filter(Char::isDigit).take(2)
                },
                label = {
                    Text("Máximo de intentos (1 a 10)")
                },
                modifier = Modifier.fillMaxWidth()
            )

            preguntas.forEachIndexed { i, pregunta ->

                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {

                        Text(
                            "Pregunta ${i + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Paleta.AzulOscuro
                        )

                        OutlinedTextField(
                            value = pregunta.enunciado,
                            onValueChange = { nuevo ->

                                preguntas = preguntas
                                    .toMutableList()
                                    .also {
                                        it[i] = pregunta.copy(
                                            enunciado = nuevo.take(1000)
                                        )
                                    }
                            },
                            label = { Text("Enunciado") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Dificultad")

                        listOf(
                            "BASICA",
                            "MEDIA",
                            "AVANZADA"
                        ).forEach { nivel ->

                            Row {
                                RadioButton(
                                    selected =
                                        pregunta.dificultad == nivel,
                                    onClick = {
                                        preguntas = preguntas
                                            .toMutableList()
                                            .also {
                                                it[i] = pregunta.copy(
                                                    dificultad = nivel
                                                )
                                            }
                                    }
                                )

                                Text(
                                    nivel,
                                    modifier =
                                        Modifier.padding(top = 13.dp)
                                )
                            }
                        }

                        Text("Alternativas (marca la correcta)")

                        pregunta.alternativas.forEachIndexed {
                                j, alternativa ->

                            Row(Modifier.fillMaxWidth()) {

                                RadioButton(
                                    selected =
                                        pregunta.correcta == j,
                                    onClick = {
                                        preguntas = preguntas
                                            .toMutableList()
                                            .also {
                                                it[i] = pregunta.copy(
                                                    correcta = j
                                                )
                                            }
                                    }
                                )

                                OutlinedTextField(
                                    value = alternativa,
                                    onValueChange = { nuevo ->

                                        preguntas = preguntas
                                            .toMutableList()
                                            .also { lista ->

                                                lista[i] =
                                                    pregunta.copy(
                                                        alternativas =
                                                            pregunta.alternativas
                                                                .toMutableList()
                                                                .also {
                                                                    it[j] =
                                                                        nuevo.take(500)
                                                                }
                                                    )
                                            }
                                    },
                                    label = {
                                        Text("Alternativa ${j + 1}")
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (preguntas.size > 1) {
                            TextButton(
                                onClick = {
                                    preguntas = preguntas
                                        .toMutableList()
                                        .also {
                                            it.removeAt(i)
                                        }
                                }
                            ) {
                                Text("Quitar esta pregunta")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedButton(
                enabled =
                    preguntas.size < 10 && !procesando,
                onClick = {
                    preguntas =
                        preguntas + PreguntaFormulario()
                }
            ) {
                Text("Agregar otra pregunta")
            }

            Spacer(Modifier.height(10.dp))

            Button(
                enabled =
                    !procesando &&
                            titulo.isNotBlank() &&
                            instrucciones.isNotBlank() &&
                            (maxIntentos.toIntOrNull() ?: 0) in 1..10 &&
                            preguntas.all {
                                it.enunciado.isNotBlank() &&
                                        it.alternativas.all(String::isNotBlank)
                            },
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    scope.launch {

                        procesando = true
                        mensaje = ""
                        errorMensaje = ""

                        try {
                            val token = SesionActual.token
                                ?: error("Sesión no disponible")

                            val respuesta =
                                RetrofitClient.academicoApi
                                    .crearActividad(
                                        "Bearer $token",
                                        CrearActividadAcademicaRequest(
                                            idUnidad =
                                                opcion.idUnidad,
                                            titulo =
                                                titulo.trim(),
                                            instrucciones =
                                                instrucciones.trim(),
                                            maxIntentos =
                                                maxIntentos.toInt(),
                                            preguntas =
                                                preguntas.map { p ->
                                                    PreguntaNuevaApi(
                                                        idOa =
                                                            opcion.idOa,
                                                        enunciado =
                                                            p.enunciado.trim(),
                                                        dificultad =
                                                            p.dificultad,
                                                        alternativas =
                                                            p.alternativas.map(
                                                                String::trim
                                                            ),
                                                        correcta =
                                                            p.correcta
                                                    )
                                                }
                                        )
                                    )

                            mensaje = respuesta.mensaje
                            titulo = ""
                            preguntas = listOf(
                                PreguntaFormulario()
                            )

                            recargar()

                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            errorMensaje =
                                "No se pudo guardar: ${e.message}"
                        } finally {
                            procesando = false
                        }
                    }
                }
            ) {
                Text("Guardar actividad")
            }
        }

        if (mensaje.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            AvisoInteriorMPAZ(mensaje, exito = true)
        }

        if (errorMensaje.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            AvisoInteriorMPAZ(errorMensaje, esError = true)
        }
    }
}

@Composable
fun PantallaActividadesEstudiante(
    navController: NavHostController
) {
    var actividades by remember {
        mutableStateOf<List<ActividadAcademicaApi>>(
            emptyList()
        )
    }

    var cargando by remember {
        mutableStateOf(true)
    }

    var mensaje by remember {
        mutableStateOf("")
    }

    LaunchedEffect(Unit) {
        try {
            val token = SesionActual.token
                ?: error("Sesión no disponible")

            actividades =
                RetrofitClient.academicoApi
                    .obtenerActividadesEstudiante(
                        "Bearer $token"
                    ).actividades

        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            mensaje =
                "No se pudieron cargar actividades: ${e.message}"
        } finally {
            cargando = false
        }
    }

    Column(
        Modifier.fillMaxSize()
            .background(Paleta.Fondo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        EncabezadoInteriorMPAZ(
            navController,
            titulo = "Mis actividades asignadas",
            descripcion = "Actividades autorizadas y asignadas a tu usuario.",
            rol = "ESTUDIANTE"
        )
        Spacer(Modifier.height(16.dp))

        if (cargando) CircularProgressIndicator()

        if (mensaje.isNotBlank()) {
            AvisoInteriorMPAZ(mensaje, esError = true)
        }

        if (!cargando && actividades.isEmpty()) {
            AvisoInteriorMPAZ("No hay actividades disponibles.")
        }

        actividades.forEach { actividad ->

            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(16.dp)) {

                    Text(
                        actividad.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Paleta.AzulOscuro
                    )

                    Text("Unidad: ${actividad.unidad}")

                    Text(
                        "Instrucciones: ${actividad.instrucciones}"
                    )

                    Text(
                        "Máximo de intentos: ${actividad.maxIntentos}"
                    )

                    actividad.preguntas.forEachIndexed {
                            i, pregunta ->

                        Spacer(Modifier.height(10.dp))

                        Text("${i + 1}. ${pregunta.enunciado}")

                        Text(
                            "OA: ${pregunta.objetivo} " +
                                    "· ${pregunta.dificultad}"
                        )

                        pregunta.alternativas.forEach {
                                alternativa ->

                            Text("• ${alternativa.texto}")
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        AvisoInteriorMPAZ(
            "Las respuestas, intentos y calificaciones estarán disponibles " +
                    "cuando se integre Gestión de Resultados."
        )
    }
}