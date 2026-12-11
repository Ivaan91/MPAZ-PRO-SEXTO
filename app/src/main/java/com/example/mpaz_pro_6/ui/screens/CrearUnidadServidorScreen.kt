package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.*
import com.example.mpaz_pro_6.ui.theme.Paleta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

@Composable
fun PantallaCrearUnidadServidor(navController: NavHostController) {
    val scope = rememberCoroutineScope()
    var asignaturas by remember { mutableStateOf<List<AsignaturaCatalogo>>(emptyList()) }
    var objetivos by remember { mutableStateOf<List<ObjetivoCatalogo>>(emptyList()) }
    var idAsignatura by rememberSaveable { mutableStateOf<Int?>(null) }
    var idOa by rememberSaveable { mutableStateOf<Int?>(null) }
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var cargando by remember { mutableStateOf(true) }
    var guardando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var unidadCreadaId by rememberSaveable { mutableStateOf<Int?>(null) }
    var errorMensaje by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val token = SesionActual.token
            if (token.isNullOrBlank()) {
                errorMensaje = "No existe una sesión activa."
            } else {
                val respuesta = RetrofitClient.academicoApi
                    .obtenerCatalogos("Bearer $token")
                asignaturas = respuesta.asignaturas
                objetivos = respuesta.objetivos
                idAsignatura = respuesta.asignaturas.singleOrNull()?.idAsignatura
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorMensaje = "No se pudieron cargar los catálogos."
        } finally {
            cargando = false
        }
    }

    val objetivosDisponibles = objetivos.filter { it.idAsignatura == idAsignatura }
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
            titulo = "Crear unidad académica",
            descripcion = "Elige un objetivo y escribe el tema de tu unidad."
        )
        Spacer(Modifier.height(20.dp))
        if (cargando) {
            CircularProgressIndicator(color = Paleta.Azul)
        } else {
            SeccionInteriorMPAZ("1. Tu asignatura")
            if (asignaturas.isEmpty()) {
                AvisoInteriorMPAZ("No tienes una asignatura asignada. Consulta con UTP.")
            } else {
                TarjetaInteriorMPAZ {
                    Text(asignaturas.first().nombre, fontWeight = FontWeight.Bold, color = Paleta.AzulOscuro)
                }
            }

            Spacer(Modifier.height(14.dp))
            SeccionInteriorMPAZ("2. Objetivo de aprendizaje", "Elige el objetivo que trabajarás en esta unidad")
            if (idAsignatura == null) {
                AvisoInteriorMPAZ("No tienes una asignatura asignada.")
            } else if (objetivosDisponibles.isEmpty()) {
                AvisoInteriorMPAZ("No hay objetivos para esta asignatura.")
            }
            objetivosDisponibles.forEach { objetivo ->
                TarjetaInteriorMPAZ(Modifier.padding(bottom = 8.dp)
                    .clickable { idOa = objetivo.idOa }) {
                    Row(verticalAlignment = Alignment.Top) {
                        RadioButton(
                            selected = idOa == objetivo.idOa,
                            onClick = { idOa = objetivo.idOa }
                        )
                        Spacer(Modifier.width(6.dp))
                        Column {
                            Text(objetivo.codigoOficial,
                                color = Paleta.AzulOscuro,
                                fontWeight = FontWeight.Bold)
                            objetivo.descripcion?.let {
                                Spacer(Modifier.height(4.dp))
                                Text(it, color = Paleta.TextoSuave,
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SeccionInteriorMPAZ("3. Información de la unidad")
            TarjetaInteriorMPAZ {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { if (it.length <= 150) titulo = it },
                    label = { Text("Tema de la unidad") },
                    supportingText = { Text("El sistema asignará el número automáticamente.") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = descripcion,
                    onValueChange = { if (it.length <= 2000) descripcion = it },
                    label = { Text("Descripción de la unidad") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(16.dp))
            Button(
                enabled = !guardando && idAsignatura != null && idOa != null &&
                        titulo.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                onClick = {
                    val asignatura = idAsignatura
                    val objetivo = idOa
                    val token = SesionActual.token
                    if (asignatura == null || objetivo == null || token.isNullOrBlank()) {
                        errorMensaje = "Completa los datos y verifica tu sesión."
                    } else {
                        scope.launch {
                            guardando = true
                            errorMensaje = null
                            mensaje = null
                            unidadCreadaId = null
                            try {
                                val respuesta = RetrofitClient.academicoApi.crearUnidad(
                                    "Bearer $token",
                                    CrearUnidadRequest(
                                        idAsignatura = asignatura,
                                        idOa = objetivo,
                                        titulo = titulo.trim(),
                                        descripcion = descripcion.trim()
                                    )
                                )
                                mensaje = "${respuesta.unidad.titulo} creada. Ya puedes agregar contenidos."
                                unidadCreadaId = respuesta.unidad.idUnidad
                                titulo = ""
                                descripcion = ""
                                idOa = null
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: HttpException) {
                                errorMensaje = when (e.code()) {
                                    400 -> "Revisa los datos ingresados."
                                    401 -> "Tu sesión no es válida."
                                    403 -> "No tienes permiso para crear unidades en esta asignatura."
                                    409 -> "Ya existe una unidad con ese título."
                                    422 -> "El objetivo no pertenece a la asignatura."
                                    else -> "Error HTTP ${e.code()}"
                                }
                            } catch (e: IOException) {
                                errorMensaje = "No se pudo conectar con el servidor."
                            } catch (e: Exception) {
                                errorMensaje = "No se pudo crear la unidad."
                            } finally {
                                guardando = false
                            }
                        }
                    }
                }
            ) { Text(if (guardando) "Guardando..." else "Crear unidad") }
        }
        mensaje?.let {
            Spacer(Modifier.height(12.dp))
            AvisoInteriorMPAZ(it, exito = true)
            unidadCreadaId?.let { id ->
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    navController.navigate("mis_unidades_servidor?unidadId=$id") {
                        popUpTo("crear_unidad_servidor") { inclusive = true }
                    }
                }) { Text("Gestionar unidad creada") }
            }
        }
        errorMensaje?.let {
            Spacer(Modifier.height(12.dp))
            AvisoInteriorMPAZ(it, esError = true)
        }
    }
}