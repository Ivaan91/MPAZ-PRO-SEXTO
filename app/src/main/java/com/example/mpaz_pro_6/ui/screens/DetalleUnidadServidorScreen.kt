package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.mpaz_pro_6.repository.ResultadosRepository
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.*
import com.example.mpaz_pro_6.ui.theme.Paleta
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

@Composable
fun PantallaDetalleUnidadServidor(
    navController: NavHostController,
    idUnidad: Int
) {
    var contenidos by remember(idUnidad) {
        mutableStateOf<List<ContenidoAcademico>>(emptyList())
    }
    var actividades by remember(idUnidad) {
        mutableStateOf<List<ActividadAcademicaApi>>(emptyList())
    }
    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var recarga by remember { mutableIntStateOf(0) }
    var mostrarContenidos by remember(idUnidad) { mutableStateOf(false) }
    var mostrarActividades by remember(idUnidad) { mutableStateOf(false) }

    // Gestion de Resultados: informacion real por unidad (puerto 3003).
    val resultadosRepository = remember { ResultadosRepository() }
    val scope = rememberCoroutineScope()
    var progresoUnidad by remember(idUnidad) { mutableStateOf<ProgresoUnidadApi?>(null) }
    var historiales by remember(idUnidad) {
        mutableStateOf<Map<Int, HistorialIntentosResponse>>(emptyMap())
    }
    var cargandoProgreso by remember(idUnidad) { mutableStateOf(true) }
    var errorProgreso by remember(idUnidad) { mutableStateOf<String?>(null) }
    var guardandoContenido by remember(idUnidad) { mutableStateOf<Int?>(null) }
    var avisoContenido by remember(idUnidad) { mutableStateOf<String?>(null) }
    var errorContenido by remember(idUnidad) { mutableStateOf<String?>(null) }

    // Al regresar desde la pantalla de actividades se actualizan los intentos.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, evento ->
            if (evento == Lifecycle.Event.ON_RESUME) recarga++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(idUnidad, recarga) {
        cargandoProgreso = true
        errorProgreso = null
        try {
            val actual = resultadosRepository.obtenerMiProgreso()
                .unidades.firstOrNull { it.idUnidad == idUnidad }
            progresoUnidad = actual

            // La calificacion del ultimo intento NO es el porcentaje de avance.
            val resultados = mutableMapOf<Int, HistorialIntentosResponse>()
            actual?.actividades
                ?.filter { it.intentosRealizados > 0 }
                ?.forEach { estado ->
                    try {
                        resultados[estado.idActividad] =
                            resultadosRepository.obtenerIntentos(estado.idActividad)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        // Sin historial, aun mostramos intentos y avance real.
                    }
                }
            historiales = resultados
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            progresoUnidad = null
            historiales = emptyMap()
            errorProgreso = "No se pudo obtener el progreso (HTTP ${e.code()})."
        } catch (_: Exception) {
            progresoUnidad = null
            historiales = emptyMap()
            errorProgreso = "No se pudo conectar con Gestion de Resultados."
        } finally {
            cargandoProgreso = false
        }
    }

    LaunchedEffect(idUnidad, recarga) {
        cargando = true
        error = null
        contenidos = emptyList()
        actividades = emptyList()
        try {
            val token = SesionActual.token ?: error("Sesión no disponible")
            val autorizacion = "Bearer $token"
            contenidos = RetrofitClient.academicoApi
                .obtenerContenidosAutorizados(autorizacion)
                .contenidos.filter { it.idUnidad == idUnidad }
            actividades = RetrofitClient.academicoApi
                .obtenerActividadesEstudiante(autorizacion)
                .actividades.filter { it.idUnidad == idUnidad }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            error = "No se pudieron cargar los datos. HTTP ${e.code()}"
        } catch (e: Exception) {
            error = "No se pudo consultar la unidad. Comprueba la conexión."
        } finally {
            cargando = false
        }
    }

    val unidad = contenidos.firstOrNull()
    val actividadPrincipal = actividades.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paleta.Fondo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Paleta.Texto)
                }
                Column {
                    Text("Unidad académica", fontWeight = FontWeight.Bold,
                        fontSize = 18.sp, color = Paleta.Texto)
                    Text(unidad?.asignatura ?: "Cargando asignatura...",
                        fontSize = 12.sp, color = Paleta.TextoSuave)
                }
            }

            Spacer(Modifier.height(16.dp))
            if (cargando) CircularProgressIndicator(color = Paleta.Azul)
            error?.let { Text(it, color = Paleta.Rojo) }

            if (!cargando && error == null && unidad == null) {
                Text("Esta unidad no tiene contenidos autorizados para tu usuario.",
                    color = Paleta.TextoSuave)
            }

            unidad?.let { datos ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Paleta.Azul.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(datos.objetivo,
                            color = Color(0xFF374151), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(datos.unidad, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                            color = Paleta.Texto, modifier = Modifier.padding(vertical = 4.dp))
                        Spacer(Modifier.height(6.dp))
                        if (cargandoProgreso) {
                            Text("Consultando avance de esta unidad...",
                                fontSize = 12.sp, color = Paleta.AzulOscuro)
                        } else if (progresoUnidad != null) {
                            val avance = progresoUnidad!!
                            Text("${avance.porcentajeAvance}% de avance en esta unidad",
                                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                color = Paleta.AzulOscuro)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (avance.porcentajeAvance / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = Paleta.Azul,
                                trackColor = Color.White
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${avance.contenidosCompletados.size} de ${avance.totalContenidos} contenidos " +
                                        "· ${avance.actividadesCompletadas} de ${avance.totalActividades} actividades respondidas",
                                fontSize = 12.sp, color = Paleta.AzulOscuro
                            )
                        } else {
                            Text(
                                errorProgreso ?: "Aun no hay datos de avance para esta unidad.",
                                fontSize = 12.sp, color = Paleta.AzulOscuro
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                BotonActualizarMPAZ(
                    texto = "Actualizar progreso",
                    enabled = !cargandoProgreso && guardandoContenido == null,
                    onClick = { recarga++ }
                )
                avisoContenido?.let {
                    Spacer(Modifier.height(8.dp))
                    AvisoInteriorMPAZ(it, exito = true)
                }
                errorContenido?.let {
                    Spacer(Modifier.height(8.dp))
                    AvisoInteriorMPAZ(it, esError = true)
                }

                Spacer(Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Objetivo de aprendizaje", fontWeight = FontWeight.Bold,
                            fontSize = 12.sp, color = Paleta.Azul)
                        Spacer(Modifier.height(4.dp))
                        Text(datos.objetivo, fontSize = 14.sp, color = Paleta.Texto)
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text("Ruta de aprendizaje", fontWeight = FontWeight.Bold,
                    fontSize = 16.sp, color = Paleta.Texto)
                Spacer(Modifier.height(4.dp))
                Text("Toca cada etapa para ver u ocultar su información.",
                    fontSize = 12.sp, color = Paleta.TextoSuave)
                Spacer(Modifier.height(8.dp))

                PasoUnidadReal(
                    icono = Icons.Default.MenuBook,
                    etiqueta = "Contenido",
                    titulo = if (contenidos.size == 1) contenidos.first().titulo
                    else "Contenidos (${contenidos.size})",
                    detalle = if (contenidos.size == 1) "1 contenido autorizado"
                    else "${contenidos.size} contenidos autorizados",
                    disponible = true,
                    expandido = mostrarContenidos,
                    onClick = { mostrarContenidos = !mostrarContenidos }
                )
                if (mostrarContenidos) {
                    contenidos.forEach { contenido ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(contenido.titulo, fontWeight = FontWeight.Bold, color = Paleta.Texto)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    contenido.explicacion,
                                    color = Paleta.Texto,
                                    fontSize = 14.sp,
                                    lineHeight = 22.sp
                                )
                                contenido.ejemplo?.let {
                                    Spacer(Modifier.height(10.dp))
                                    Text("Ejemplo: $it", color = Paleta.AzulOscuro,
                                        fontSize = 13.sp, lineHeight = 20.sp)
                                }
                                contenido.ideaClave?.let {
                                    Spacer(Modifier.height(8.dp))
                                    Text("Idea clave: $it", color = Paleta.AmbarOscuro,
                                        fontSize = 13.sp, lineHeight = 20.sp)
                                }
                                Spacer(Modifier.height(12.dp))
                                val completado = progresoUnidad?.contenidosCompletados
                                    ?.contains(contenido.idContenido) == true
                                if (completado) {
                                    Text("✓ Contenido completado", color = Paleta.VerdeOscuro,
                                        fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                } else {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                guardandoContenido = contenido.idContenido
                                                avisoContenido = null
                                                errorContenido = null
                                                try {
                                                    val respuesta = resultadosRepository
                                                        .completarContenido(contenido.idContenido)
                                                    avisoContenido = respuesta.mensaje
                                                    recarga++
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: HttpException) {
                                                    errorContenido = "No se pudo guardar (HTTP ${e.code()})."
                                                } catch (_: Exception) {
                                                    errorContenido = "No se pudo guardar el contenido. " +
                                                            "Verifica la conexion con Resultados."
                                                } finally {
                                                    guardandoContenido = null
                                                }
                                            }
                                        },
                                        enabled = !cargandoProgreso && progresoUnidad != null &&
                                                guardandoContenido == null,
                                        colors = ButtonDefaults.buttonColors(containerColor = Paleta.Azul),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(if (guardandoContenido == contenido.idContenido)
                                            "Guardando..." else "Marcar como estudiado")
                                    }
                                }
                            }
                        }
                    }
                }

                PasoUnidadReal(
                    icono = Icons.Default.Edit,
                    etiqueta = "Actividad",
                    titulo = actividadPrincipal?.titulo ?: "Actividad educativa",
                    detalle = if (actividades.isEmpty()) "Aún no hay actividades publicadas"
                    else {
                        val cantidad = actividades.sumOf { it.preguntas.size }
                        val respondidas = progresoUnidad?.actividades
                            ?.count { it.completada } ?: 0
                        val preguntas = if (cantidad == 1) "1 pregunta" else "$cantidad preguntas"
                        "$preguntas · $respondidas de ${actividades.size} actividades respondidas"
                    },
                    disponible = actividades.isNotEmpty(),
                    expandido = mostrarActividades,
                    onClick = { mostrarActividades = !mostrarActividades }
                )
                if (mostrarActividades) {
                    actividades.forEach { actividad ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(Modifier.padding(16.dp)) {
                                Text(actividad.titulo, fontWeight = FontWeight.Bold, color = Paleta.Texto)
                                Text(actividad.instrucciones, fontSize = 12.sp, color = Paleta.TextoSuave)
                                Text("Máximo de intentos: ${actividad.maxIntentos}",
                                    fontSize = 12.sp, color = Paleta.TextoSuave)
                                val estado = progresoUnidad?.actividades
                                    ?.firstOrNull { it.idActividad == actividad.idActividad }
                                if (estado != null) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        if (estado.completada) "Actividad respondida" else "Actividad pendiente",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (estado.completada) Paleta.VerdeOscuro else Paleta.AzulOscuro
                                    )
                                    Text(
                                        "Intentos restantes: ${estado.intentosRestantes} de ${estado.maxIntentos}",
                                        fontSize = 12.sp, color = Paleta.TextoSuave
                                    )
                                    historiales[actividad.idActividad]?.intentos?.lastOrNull()?.let { ultimo ->
                                        Text(
                                            "Ultimo resultado: ${ultimo.porcentaje.roundToInt()}% " +
                                                    "(intento ${ultimo.numeroIntento})",
                                            fontSize = 13.sp, color = Paleta.AzulOscuro
                                        )
                                    }
                                }
                                actividad.preguntas.forEachIndexed { i, pregunta ->
                                    Spacer(Modifier.height(8.dp))
                                    Text("${i + 1}. ${pregunta.enunciado}", color = Paleta.Texto)
                                    pregunta.alternativas.forEach { alternativa ->
                                        Text("• ${alternativa.texto}", color = Paleta.Texto)
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Button(
                                    onClick = {
                                        navController.navigate("actividades_estudiante_servidor?actividadId=${actividad.idActividad}")
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = Paleta.Azul)
                                ) {
                                    Text("Ir a resolver la actividad")
                                }
                                Text(
                                    "Abre esta actividad para responder las preguntas.",
                                    fontSize = 11.sp, color = Paleta.TextoSuave
                                )
                            }
                        }
                    }
                }

                PasoUnidadReal(
                    icono = Icons.Default.EmojiEvents,
                    etiqueta = "Desafío",
                    titulo = "Desafío de aplicación",
                    detalle = "Etapa no habilitada por ahora",
                    disponible = false,
                    onClick = {}
                )
                PasoUnidadReal(
                    icono = Icons.Default.Quiz,
                    etiqueta = "Prueba final",
                    titulo = "Comprueba lo aprendido",
                    detalle = "Prueba final no habilitada por ahora",
                    disponible = false,
                    onClick = {}
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PasoUnidadReal(
    icono: ImageVector,
    etiqueta: String,
    titulo: String,
    detalle: String,
    disponible: Boolean,
    expandido: Boolean = false,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            .clickable(enabled = disponible, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (disponible) Color.White else Paleta.Bloqueado
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (disponible) icono else Icons.Default.Lock,
                contentDescription = null,
                tint = if (disponible) Paleta.Azul else Paleta.TextoSuave)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(etiqueta, fontSize = 11.sp, color = Paleta.TextoSuave)
                Text(titulo, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    color = if (disponible) Paleta.Texto else Paleta.TextoSuave)
                Text(detalle, fontSize = 12.sp, color = Paleta.TextoSuave)
            }
            if (disponible) {
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = if (expandido) "Contraer" else "Expandir",
                    tint = Paleta.TextoSuave,
                    modifier = Modifier.rotate(if (expandido) 90f else 0f)
                )
            }
        }
    }
}