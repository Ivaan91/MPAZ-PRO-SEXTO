package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import java.io.IOException

@Composable
fun PantallaCrearContenidoServidor(navController: NavHostController, unidadId: Int = 0) {
    val scope = rememberCoroutineScope()
    var opciones by remember { mutableStateOf<List<OpcionUnidad>>(emptyList()) }
    var seleccionada by remember { mutableStateOf<OpcionUnidad?>(null) }
    var contenidos by remember { mutableStateOf<List<ContenidoEditableApi>>(emptyList()) }
    var editandoId by remember { mutableStateOf<Int?>(null) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var explicacion by rememberSaveable { mutableStateOf("") }
    var cargando by remember { mutableStateOf(true) }
    var cargandoContenidos by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }
    var enviandoRevision by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }

    fun limpiarFormulario() {
        editandoId = null
        titulo = ""
        explicacion = ""
    }

    LaunchedEffect(Unit) {
        try {
            val token = SesionActual.token
                ?: throw IllegalStateException("Sesión no disponible")
            opciones = RetrofitClient.academicoApi
                .obtenerOpcionesDocente("Bearer $token").opciones.filter { unidadId == 0 || it.idUnidad == unidadId }
            seleccionada = opciones.firstOrNull()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMensaje = "No se pudieron cargar las unidades. Revisa la conexión."
        } finally {
            cargando = false
        }
    }

    // Al seleccionar otra unidad, se recuperan sus contenidos reales.
    LaunchedEffect(seleccionada?.idUnidad) {
        val idUnidad = seleccionada?.idUnidad
        contenidos = emptyList()
        limpiarFormulario()
        errorMensaje = null
        if (idUnidad == null) return@LaunchedEffect

        cargandoContenidos = true
        try {
            val token = SesionActual.token
                ?: throw IllegalStateException("Sesión no disponible")
            contenidos = RetrofitClient.academicoApi
                .obtenerContenidosDeUnidad("Bearer $token", idUnidad).contenidos
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMensaje = "No se pudieron consultar los contenidos de la unidad."
        } finally {
            cargandoContenidos = false
        }
    }

    val bloqueado = guardando || enviandoRevision
    val formaTarjeta = RoundedCornerShape(16.dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paleta.Fondo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        // Encabezado visual del perfil Docente, con ámbar y azul originales.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(Paleta.AmbarClaro, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("D", color = Paleta.AmbarOscuro, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("GESTIÓN DOCENTE", fontSize = 11.sp, color = Paleta.TextoSuave)
                Text(
                    "Contenidos educativos",
                    fontSize = 21.sp,
                    color = Paleta.Texto,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        OutlinedButton(
            onClick = { navController.popBackStack() },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Paleta.AzulOscuro)
        ) { Text("Volver al inicio") }

        Spacer(Modifier.height(12.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Paleta.AzulOscuro),
            shape = formaTarjeta,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text(
                    "Prepara material de tus unidades en borrador y envíalo a revisión UTP.",
                    color = Color.White.copy(alpha = 0.96f),
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        TituloSeccionDocente("1", "Seleccionar unidad", "Solo aparecen tus unidades en borrador.")
        Spacer(Modifier.height(10.dp))

        if (cargando) {
            CircularProgressIndicator(color = Paleta.Azul)
        } else if (opciones.isEmpty()) {
            AvisoContenidoDocente("No tienes unidades en borrador disponibles.", Paleta.AzulClaro,
                Paleta.AzulOscuro)
        } else {
            opciones.sortedBy { numeroUnidadMPAZ(it.unidad) }.forEach { opcion ->
                val activa = seleccionada == opcion
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 9.dp)
                        .border(
                            width = if (activa) 2.dp else 1.dp,
                            color = if (activa) Paleta.Azul else Paleta.Borde,
                            shape = formaTarjeta
                        )
                        .clickable(enabled = !bloqueado) {
                            seleccionada = opcion
                            mensaje = null
                        },
                    shape = formaTarjeta,
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = activa,
                            enabled = !bloqueado,
                            onClick = {
                                seleccionada = opcion
                                mensaje = null
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = Paleta.Azul)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(opcion.asignatura, color = Paleta.AzulOscuro,
                                fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(opcion.unidad, color = Paleta.Texto,
                                fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("OA: ${opcion.objetivo}", color = Paleta.TextoSuave,
                                fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        TituloSeccionDocente("2", "Contenidos existentes", "Selecciona uno para editarlo.")
        Spacer(Modifier.height(10.dp))

        if (cargandoContenidos) {
            CircularProgressIndicator(color = Paleta.Azul)
        } else if (seleccionada != null && contenidos.isEmpty()) {
            AvisoContenidoDocente("Esta unidad aún no tiene contenidos.", Paleta.AzulClaro,
                Paleta.AzulOscuro)
        }

        contenidos.forEach { contenido ->
            var expandido by remember(contenido.idContenido) { mutableStateOf(false) }
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = formaTarjeta
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(contenido.titulo, modifier = Modifier.weight(1f),
                            color = Paleta.Texto, fontSize = 15.sp,
                            fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text("BORRADOR", fontSize = 10.sp, color = Paleta.AmbarOscuro,
                            modifier = Modifier.background(Paleta.AmbarClaro,
                                RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 5.dp))
                    }
                    Spacer(Modifier.height(7.dp))
                    Text(contenido.explicacion, color = Paleta.TextoSuave, fontSize = 13.sp,
                        maxLines = if (expandido) Int.MAX_VALUE else 3,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    TextButton(onClick = { expandido = !expandido }) {
                        Text(if (expandido) "Ver menos" else "Ver contenido completo")
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        enabled = !bloqueado && !cargandoContenidos,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Paleta.Azul),
                        onClick = {
                            editandoId = contenido.idContenido
                            titulo = contenido.titulo
                            explicacion = contenido.explicacion
                            mensaje = null
                            errorMensaje = null
                        }
                    ) { Text("Editar contenido") }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        TituloSeccionDocente(
            "3",
            if (editandoId == null) "Nuevo contenido" else "Editar contenido",
            "Completa el título y la explicación."
        )
        Spacer(Modifier.height(10.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = formaTarjeta
        ) {
            Column(Modifier.padding(16.dp)) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { if (it.length <= 150) titulo = it },
                    label = { Text("Título del contenido") },
                    singleLine = true,
                    enabled = seleccionada != null && !bloqueado,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = explicacion,
                    onValueChange = { if (it.length <= 4000) explicacion = it },
                    label = { Text("Explicación") },
                    minLines = 4,
                    enabled = seleccionada != null && !bloqueado,
                    modifier = Modifier.fillMaxWidth()
                )
                if (editandoId != null) {
                    TextButton(onClick = { limpiarFormulario() }, enabled = !bloqueado,
                        colors = ButtonDefaults.textButtonColors(contentColor = Paleta.Azul)) {
                        Text("Cancelar edición")
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    enabled = !bloqueado && !cargandoContenidos && seleccionada != null &&
                            titulo.isNotBlank() && explicacion.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Paleta.Azul),
                    onClick = {
                        val opcion = seleccionada
                        val token = SesionActual.token
                        if (opcion == null || token.isNullOrBlank()) {
                            errorMensaje = "Selecciona una unidad e inicia sesión."
                        } else {
                            scope.launch {
                                guardando = true
                                errorMensaje = null
                                mensaje = null
                                try {
                                    val id = editandoId
                                    val confirmacion = if (id == null) {
                                        val respuesta = RetrofitClient.academicoApi.crearContenido(
                                            "Bearer $token",
                                            CrearContenidoRequest(opcion.idUnidad, opcion.idOa,
                                                titulo.trim(), explicacion.trim())
                                        )
                                        "${respuesta.mensaje}. Estado: ${respuesta.contenido.estado}"
                                    } else {
                                        RetrofitClient.academicoApi.editarContenido(
                                            "Bearer $token", id,
                                            EditarContenidoRequest(titulo.trim(), explicacion.trim())
                                        ).mensaje
                                    }
                                    limpiarFormulario()
                                    mensaje = confirmacion
                                    try {
                                        contenidos = RetrofitClient.academicoApi.obtenerContenidosDeUnidad(
                                            "Bearer $token", opcion.idUnidad
                                        ).contenidos
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        errorMensaje = "Guardado confirmado, pero no se pudo actualizar la lista."
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: HttpException) {
                                    errorMensaje = when (e.code()) {
                                        400 -> "Revisa el título y la explicación."
                                        401 -> "La sesión venció. Vuelve a iniciar sesión."
                                        403 -> "No tienes permiso para modificar este contenido."
                                        404 -> "La unidad o el contenido no existe."
                                        409 -> "La unidad ya no permite cambios."
                                        else -> "Error HTTP ${e.code()}"
                                    }
                                } catch (e: IOException) {
                                    errorMensaje = "No se pudo conectar al servidor."
                                } catch (e: Exception) {
                                    errorMensaje = "No se pudo guardar el contenido."
                                } finally {
                                    guardando = false
                                }
                            }
                        }
                    }
                ) {
                    Text(if (guardando) "Guardando..." else if (editandoId == null)
                        "Guardar borrador" else "Guardar cambios")
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        OutlinedButton(
            enabled = seleccionada != null && contenidos.isNotEmpty() && !cargandoContenidos &&
                    !bloqueado && editandoId == null && titulo.isBlank() && explicacion.isBlank(),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Paleta.AzulOscuro),
            onClick = {
                val opcion = seleccionada
                val token = SesionActual.token
                if (opcion == null || token.isNullOrBlank()) {
                    errorMensaje = "Selecciona una unidad e inicia sesión."
                } else {
                    scope.launch {
                        enviandoRevision = true
                        errorMensaje = null
                        mensaje = null
                        try {
                            val respuesta = RetrofitClient.academicoApi.enviarUnidadRevision(
                                "Bearer $token", opcion.idUnidad
                            )
                            opciones = opciones.filterNot { it.idUnidad == opcion.idUnidad }
                            seleccionada = opciones.firstOrNull()
                            mensaje = respuesta.mensaje
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: HttpException) {
                            errorMensaje = when (e.code()) {
                                400 -> "La unidad necesita contenidos antes de enviarse."
                                401 -> "La sesión venció. Vuelve a iniciar sesión."
                                403 -> "No tienes permiso para enviar esta unidad."
                                409 -> "La unidad ya no está en borrador."
                                else -> "Error HTTP ${e.code()}"
                            }
                        } catch (e: IOException) {
                            errorMensaje = "No se pudo conectar al servidor."
                        } catch (e: Exception) {
                            errorMensaje = "No se pudo enviar la unidad."
                        } finally {
                            enviandoRevision = false
                        }
                    }
                }
            }
        ) { Text(if (enviandoRevision) "Enviando..." else "Enviar a revisión UTP") }

        mensaje?.let {
            Spacer(Modifier.height(12.dp))
            AvisoContenidoDocente(it, Paleta.VerdeClaro, Paleta.VerdeOscuro)
        }
        errorMensaje?.let {
            Spacer(Modifier.height(12.dp))
            AvisoContenidoDocente(it, Paleta.RojoClaro, Paleta.RojoOscuro)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TituloSeccionDocente(numero: String, titulo: String, descripcion: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(32.dp)
                .background(Paleta.AmbarClaro, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(numero, color = Paleta.AmbarOscuro, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(titulo, color = Paleta.Texto, fontSize = 16.sp,
                fontWeight = FontWeight.Bold)
            Text(descripcion, color = Paleta.TextoSuave, fontSize = 12.sp)
        }
    }
}

@Composable
private fun AvisoContenidoDocente(mensaje: String, fondo: Color, tinta: Color) {
    Card(
        colors = CardDefaults.cardColors(containerColor = fondo),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(mensaje, modifier = Modifier.padding(14.dp), color = tinta,
            fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}