package com.example.mpaz_pro_6.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.*
import com.example.mpaz_pro_6.ui.theme.Paleta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException

@Composable
fun PantallaHomeUTP(navController: NavHostController) {
    val scope = rememberCoroutineScope()
    var docentes by remember { mutableStateOf<List<DocenteUtpApi>>(emptyList()) }
    var docenteFiltro by remember { mutableStateOf<Int?>(null) }
    var mostrandoLista by remember { mutableStateOf(false) }
    var unidadesDocente by remember { mutableStateOf<List<UnidadPendienteApi>>(emptyList()) }
    var filtroEstado by remember { mutableStateOf("TODAS") }
    var pendientes by remember { mutableStateOf<List<UnidadPendienteApi>>(emptyList()) }
    var seleccionadaId by remember { mutableStateOf<Int?>(null) }
    var detalle by remember { mutableStateOf<DetalleRevisionResponse?>(null) }
    var actividades by remember { mutableStateOf<List<ActividadAcademicaApi>>(emptyList()) }
    var observacion by rememberSaveable { mutableStateOf("") }
    var cargando by remember { mutableStateOf(true) }
    var procesando by remember { mutableStateOf(false) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    suspend fun cargarUnidad(idUnidad: Int) {
        val token = SesionActual.token ?: throw IllegalStateException("Sesión no disponible")
        detalle = null
        actividades = emptyList()
        val auth = "Bearer $token"
        val nuevoDetalle = RetrofitClient.academicoApi.obtenerDetalleUtp(auth, idUnidad)
        val nuevasActividades = RetrofitClient.academicoApi
            .obtenerActividadesUtp(auth, idUnidad).actividades
        detalle = nuevoDetalle
        actividades = nuevasActividades
    }

    suspend fun cargarPendientes() {
        val token = SesionActual.token ?: throw IllegalStateException("Sesión no disponible")
        val lista = RetrofitClient.academicoApi
            .obtenerPendientesUtp("Bearer $token").unidades
        docentes = RetrofitClient.academicoApi.obtenerDocentesUtp("Bearer $token").docentes
        pendientes = lista
        unidadesDocente = docenteFiltro?.let { RetrofitClient.academicoApi.obtenerUnidadesDocenteUtp("Bearer $token", it).unidades } ?: emptyList()
        val filtradas = lista.filter { docenteFiltro == null || it.idDocente == docenteFiltro }
        val elegida = filtradas.firstOrNull { it.idUnidad == seleccionadaId }
        seleccionadaId = elegida?.idUnidad
        if (elegida == null) {
            detalle = null
            actividades = emptyList()
        } else {
            cargarUnidad(elegida.idUnidad)
        }
    }

    LaunchedEffect(Unit) {
        try {
            cargarPendientes()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMensaje = "No se pudieron cargar las revisiones del servidor."
        } finally {
            cargando = false
        }
    }

    val visibles = pendientes.filter { docenteFiltro == null || it.idDocente == docenteFiltro }
    val seleccionada = visibles.firstOrNull { it.idUnidad == seleccionadaId }
    val scroll = rememberScrollState()
    fun volverNivel() {
        if (seleccionadaId != null) {
            seleccionadaId = null; detalle = null; actividades = emptyList(); observacion = ""
        } else {
            mostrandoLista = false; docenteFiltro = null; unidadesDocente = emptyList(); filtroEstado = "TODAS"
        }
    }
    BackHandler(enabled = mostrandoLista && !cargando && !procesando) { volverNivel() }
    BackHandler(enabled = mostrandoLista && (cargando || procesando)) { }
    LaunchedEffect(mostrandoLista, docenteFiltro, seleccionadaId) { scroll.scrollTo(0) }
    val preguntasTotal = actividades.sumOf { it.preguntas.size }
    val objetivosPreguntas = actividades.flatMap { ac ->
        ac.preguntas.map { it.objetivo }
    }.distinct()

    Column(
        modifier = Modifier.fillMaxSize()
            .background(Paleta.Fondo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scroll)
            .padding(20.dp)
    ) {
        // Encabezado y distribución de la pantalla UTP original.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Revisión UTP", fontWeight = FontWeight.Bold,
                    fontSize = 22.sp, color = Paleta.Texto
                )
                Text(
                    "Revisa y autoriza las unidades enviadas por el equipo docente.",
                    fontSize = 12.sp, color = Paleta.TextoSuave
                )
            }
            Spacer(Modifier.width(8.dp))
            BotonCerrarSesion(navController = navController, rutaHome = "home_utp")
        }

        Spacer(Modifier.height(16.dp))
        BotonActualizarMPAZ(
            texto = "Actualizar revisiones",
            enabled = !cargando && !procesando,
            onClick = {
                scope.launch {
                    cargando = true
                    errorMensaje = null
                    mensaje = null
                    try {
                        cargarPendientes()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        errorMensaje = "No fue posible actualizar las unidades pendientes."
                    } finally {
                        cargando = false
                    }
                }
            }
        )

        if (cargando || procesando) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        if (!mostrandoLista) {
            TarjetaInteriorMPAZ {
                Text(cantidadMPAZ(pendientes.size, "revisión pendiente", "revisiones pendientes"), color = Paleta.AzulOscuro, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(if (pendientes.isEmpty()) "No hay unidades por revisar." else "Selecciona un docente o revisa todas.", color = Paleta.TextoSuave, fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
            Text("Equipo docente", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Paleta.Texto)
            TextButton(enabled = !cargando && !procesando, onClick = {
                docenteFiltro = null; mostrandoLista = true; filtroEstado = "TODAS"
            }) { Text("Todas las revisiones (${pendientes.size})") }
            docentes.sortedByDescending { it.pendientes }.forEach { docente ->
                TarjetaInteriorMPAZ(Modifier.padding(bottom = 8.dp).clickable(enabled = !cargando && !procesando) {
                    docenteFiltro = docente.idDocente; mostrandoLista = true; filtroEstado = "TODAS"
                    seleccionadaId = null; detalle = null; actividades = emptyList(); observacion = ""; unidadesDocente = emptyList()
                    scope.launch {
                        cargando = true; errorMensaje = null; mensaje = null
                        try { cargarPendientes() } catch (e: CancellationException) { throw e } catch (e: Exception) { errorMensaje = "No se pudieron consultar las unidades del docente." } finally { cargando = false }
                    }
                }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(docente.nombre.removeSuffix(" (Demo)"), fontWeight = FontWeight.Bold, color = Paleta.Texto)
                            Text(docente.asignatura ?: "Sin asignatura", fontSize = 12.sp, color = Paleta.TextoSuave)
                            Text(if (docente.pendientes == 0) "Sin pendientes" else if (docente.pendientes == 1) "1 pendiente" else "${docente.pendientes} pendientes", fontSize = 12.sp, color = if (docente.pendientes > 0) Paleta.AmbarOscuro else Paleta.VerdeOscuro)
                        }
                        Text("›", color = Paleta.Azul, fontSize = 24.sp)
                    }
                }
            }
        } else {
            TextButton(enabled = !cargando && !procesando, onClick = { volverNivel() }) { Text(if (seleccionadaId != null) "‹ Volver a unidades" else "‹ Volver al equipo docente") }
            if (seleccionadaId == null) {
                Text(docentes.firstOrNull { it.idDocente == docenteFiltro }?.nombre?.removeSuffix(" (Demo)") ?: "Todas las revisiones", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Paleta.Texto)
                if (docenteFiltro != null) {
                    listOf(listOf("TODAS" to "Todas", "EN_REVISION" to "Pendientes"), listOf("BORRADOR" to "Borradores", "AUTORIZADA" to "Autorizadas", "RECHAZADA" to "Rechazadas")).forEach { fila ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            fila.forEach { (valor, texto) -> FilterChip(selected = filtroEstado == valor, onClick = { filtroEstado = valor }, label = { Text(texto, fontSize = 10.sp) }, colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Paleta.AzulClaro, selectedLabelColor = Paleta.AzulOscuro), modifier = Modifier.weight(1f)) }
                        }
                    }
                }
                val lista = if (docenteFiltro == null) visibles else unidadesDocente.filter { filtroEstado == "TODAS" || it.estado == filtroEstado }
                if (lista.isEmpty() && !cargando && errorMensaje == null) AvisoInteriorMPAZ("No hay unidades en esta categoría.")
                lista.sortedWith(compareBy({ it.asignatura }, { numeroUnidadMPAZ(it.titulo) }, { it.idUnidad })).forEach { unidad ->
                    TarjetaInteriorMPAZ(Modifier.padding(top = 8.dp)) {
                        Text(unidad.titulo, fontWeight = FontWeight.Bold, color = Paleta.Texto)
                        Text(unidad.asignatura, color = Paleta.TextoSuave, fontSize = 12.sp)
                        EtiquetaEstadoMPAZ(unidad.estado)
                        if (unidad.estado == "EN_REVISION") Button(enabled = !procesando && !cargando, modifier = Modifier.fillMaxWidth(), onClick = {
                            seleccionadaId = unidad.idUnidad; observacion = ""; mensaje = null; errorMensaje = null
                            scope.launch {
                                cargando = true
                                try { cargarUnidad(unidad.idUnidad) } catch (e: CancellationException) { throw e } catch (e: Exception) { errorMensaje = "No se pudo consultar esta unidad." } finally { cargando = false }
                            }
                        }) { Text("Revisar unidad") }
                    }
                }
            }
        }
        if (seleccionada != null) {
            Spacer(Modifier.height(20.dp))

            // Conservamos la tarjeta azul original para la unidad seleccionada.
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Paleta.AzulOscuro),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        seleccionada?.asignatura ?: "Gestión académica",
                        color = Color(0xFFBFDBFE), fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        seleccionada?.titulo ?: "No hay revisiones pendientes",
                        color = Color.White, fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (visibles.size == 1) "1 unidad pendiente"
                        else "${visibles.size} unidades pendientes",
                        color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp
                    )
                    seleccionada?.let {
                        Text(
                            "Versión ${it.version}",
                            color = Color.White, fontSize = 13.sp
                        )
                    }
                    if (objetivosPreguntas.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "OA de las preguntas: ${objetivosPreguntas.joinToString()}",
                            color = Color.White, fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Paleta.AzulClaro),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, tint = Paleta.AzulOscuro)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "Estado: ${seleccionada?.estado ?: "SIN PENDIENTES"}",
                            fontWeight = FontWeight.Bold, color = Paleta.AzulOscuro
                        )
                        Text(
                            if (seleccionada != null) "Pendiente de decisión UTP"
                            else "No hay unidades para revisar por ahora",
                            fontSize = 11.sp, color = Paleta.AzulOscuro
                        )
                    }
                }
            }

        }

        if (detalle != null && seleccionada != null) {
            Spacer(Modifier.height(20.dp))
            Text(
                "Lista de verificación", fontWeight = FontWeight.Bold,
                fontSize = 16.sp, color = Paleta.Texto
            )
            Text(
                "Datos obtenidos del microservicio Académico.",
                fontSize = 12.sp, color = Paleta.TextoSuave
            )
            Spacer(Modifier.height(8.dp))
            ItemChecklistUTPReal(
                "Contenido explicativo: ${detalle!!.contenidos.size}",
                detalle!!.contenidos.isNotEmpty()
            )
            ItemChecklistUTPReal(
                "Actividades de práctica: ${actividades.size}",
                actividades.isNotEmpty()
            )
            ItemChecklistUTPReal(
                "Preguntas configuradas: $preguntasTotal",
                preguntasTotal > 0
            )
            Text(
                "Las actividades son informativas en este resumen; " +
                        "la autorización se valida definitivamente en el servidor.",
                fontSize = 11.sp, color = Paleta.TextoSuave
            )

            Spacer(Modifier.height(20.dp))
            Text(
                "Contenido educativo", fontWeight = FontWeight.Bold,
                fontSize = 16.sp, color = Paleta.Texto
            )
            detalle!!.contenidos.forEach { contenido ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            contenido.titulo, fontWeight = FontWeight.Bold,
                            fontSize = 15.sp, color = Paleta.Texto
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(contenido.explicacion, color = Paleta.Texto, fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "Actividades y preguntas", fontWeight = FontWeight.Bold,
                fontSize = 16.sp, color = Paleta.Texto
            )
            if (actividades.isEmpty()) {
                Text("Esta unidad no tiene actividades registradas.", color = Paleta.TextoSuave)
            }
            actividades.forEach { actividad ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = CardDefaults.cardColors(containerColor = Paleta.AzulClaro),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            actividad.titulo, fontWeight = FontWeight.Bold,
                            color = Paleta.AzulOscuro
                        )
                        Text(actividad.instrucciones, fontSize = 12.sp, color = Paleta.Texto)
                        Text(
                            "Máximo de intentos: ${actividad.maxIntentos}",
                            fontSize = 12.sp, color = Paleta.TextoSuave
                        )
                        actividad.preguntas.forEachIndexed { i, pregunta ->
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "${i + 1}. ${pregunta.enunciado}",
                                color = Paleta.Texto, fontWeight = FontWeight.Medium
                            )
                            Text(
                                "OA: ${pregunta.objetivo} · ${pregunta.dificultad}",
                                fontSize = 12.sp, color = Paleta.TextoSuave
                            )
                            pregunta.alternativas.forEach { alternativa ->
                                Text(
                                    "${alternativa.orden}. ${alternativa.texto}" +
                                            if (alternativa.esCorrecta == 1) " ✓ Correcta" else "",
                                    color = if (alternativa.esCorrecta == 1)
                                        Paleta.VerdeOscuro else Paleta.Texto,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "Observaciones", fontWeight = FontWeight.Bold,
                fontSize = 15.sp, color = Paleta.Texto
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = observacion,
                onValueChange = { observacion = it.take(2000) },
                label = { Text("Comentario para el docente") },
                placeholder = { Text("Ej.: Revisar los ejemplos y las preguntas...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            fun decidir(resultado: String) {
                val actual = seleccionada ?: return
                val token = SesionActual.token
                if (token.isNullOrBlank()) {
                    errorMensaje = "Sesión no disponible."
                    return
                }
                scope.launch {
                    procesando = true
                    errorMensaje = null
                    mensaje = null
                    try {
                        val respuesta = RetrofitClient.academicoApi.registrarDecisionUtp(
                            "Bearer $token", actual.idUnidad,
                            DecisionUtpRequest(resultado, observacion.trim())
                        )
                        mensaje = "${respuesta.mensaje}. Estado: ${respuesta.estado}"
                        observacion = ""
                        seleccionadaId = null
                        cargarPendientes()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: HttpException) {
                        errorMensaje = "No se registró la decisión. HTTP ${e.code()}"
                    } catch (e: Exception) {
                        errorMensaje = "No fue posible registrar la revisión."
                    } finally {
                        procesando = false
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            OutlinedButton(
                enabled = !procesando && !cargando && observacion.isNotBlank(),
                onClick = { decidir("RECHAZADA") },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Warning, null, tint = Paleta.AmbarOscuro)
                Spacer(Modifier.width(8.dp))
                Text("Solicitar cambios", color = Paleta.AmbarOscuro)
            }
            Spacer(Modifier.height(10.dp))
            Button(
                enabled = !procesando && !cargando && detalle!!.contenidos.isNotEmpty(),
                onClick = { decidir("AUTORIZADA") },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Paleta.Azul),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.CheckCircle, null)
                Spacer(Modifier.width(8.dp))
                Text("Autorizar unidad")
            }
        }

        mensaje?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = Paleta.VerdeOscuro, fontWeight = FontWeight.Medium)
        }
        errorMensaje?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = Paleta.RojoOscuro, fontWeight = FontWeight.Medium)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ItemChecklistUTPReal(texto: String, cumplido: Boolean) {
    val colorFondo = if (cumplido) Paleta.VerdeClaro else Paleta.AmbarClaro
    val colorTexto = if (cumplido) Paleta.VerdeOscuro else Paleta.AmbarOscuro
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = colorFondo),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (cumplido) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = colorTexto
            )
            Spacer(Modifier.width(10.dp))
            Text(texto, color = colorTexto, fontWeight = FontWeight.Medium)
        }
    }
}