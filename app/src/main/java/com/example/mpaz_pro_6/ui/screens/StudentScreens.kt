package com.example.mpaz_pro_6.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.ContenidoAcademico
import com.example.mpaz_pro_6.network.ProgresoEstudianteResponse
import com.example.mpaz_pro_6.network.RetrofitClient
import com.example.mpaz_pro_6.network.SesionActual
import com.example.mpaz_pro_6.repository.ResultadosRepository
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import com.example.mpaz_pro_6.ui.theme.Paleta
import com.example.mpaz_pro_6.util.NotificationHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PantallaHomeEstudiante(
    navController:
    NavHostController
) {

    val context =
        LocalContext.current


    var contenidosServidor by remember {
        mutableStateOf<List<ContenidoAcademico>>(emptyList())
    }
    var cargandoAsignaturas by remember { mutableStateOf(true) }
    var errorAsignaturas by remember { mutableStateOf<String?>(null) }
    var recargaAsignaturas by remember { mutableIntStateOf(0) }

    LaunchedEffect(recargaAsignaturas) {
        cargandoAsignaturas = true
        errorAsignaturas = null
        try {
            val token = SesionActual.token
                ?: throw IllegalStateException("Sesión no disponible")
            contenidosServidor = RetrofitClient.academicoApi
                .obtenerContenidosAutorizados("Bearer $token")
                .contenidos
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            contenidosServidor = emptyList()
            errorAsignaturas = "Error del servidor: HTTP ${e.code()}"
        } catch (e: IOException) {
            contenidosServidor = emptyList()
            errorAsignaturas = "No hay conexión con Gestión Académica."
        } catch (e: Exception) {
            contenidosServidor = emptyList()
            errorAsignaturas = "No se pudieron consultar tus asignaturas."
        } finally {
            cargandoAsignaturas = false
        }
    }

    // Progreso real desde ms-resultados (puerto 3003).
    // Se carga de forma independiente: si falla Resultados, las asignaturas
    // siguen funcionando gracias a la consulta de Gestion Academica.
    var progresoServidor by remember {
        mutableStateOf<ProgresoEstudianteResponse?>(null)
    }
    var cargandoProgreso by remember { mutableStateOf(true) }
    var errorProgreso by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(recargaAsignaturas) {
        cargandoProgreso = true
        errorProgreso = null
        try {
            progresoServidor = ResultadosRepository().obtenerMiProgreso()
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            progresoServidor = null
            errorProgreso = "No se pudo consultar el progreso (HTTP ${e.code()})."
        } catch (e: IOException) {
            progresoServidor = null
            errorProgreso = "No hay conexión con Gestión de Resultados."
        } catch (e: Exception) {
            progresoServidor = null
            errorProgreso = "No se pudo cargar tu progreso."
        } finally {
            cargandoProgreso = false
        }
    }

    // Se pondera por la cantidad de etapas de cada unidad, NO por la nota.
    // El backend considera completada una actividad si tiene un intento.
    val totalEtapas = progresoServidor?.unidades?.sumOf {
        it.totalContenidos + it.totalActividades
    } ?: 0
    val etapasCompletadas = progresoServidor?.unidades?.sumOf {
        it.contenidosCompletados.size + it.actividadesCompletadas
    } ?: 0
    val porcentajeAvance = if (totalEtapas > 0) {
        (etapasCompletadas * 100.0 / totalEtapas).roundToInt().coerceIn(0, 100)
    } else {
        0
    }

    val unidadesDisponibles = contenidosServidor.distinctBy { it.idUnidad }
    val asignaturaSugerida = unidadesDisponibles.firstOrNull()
    val nombreEstudiante = SesionActual.nombre?.trim().orEmpty()
        .ifBlank { "Estudiante" }
    val inicialesEstudiante = nombreEstudiante.split(" ")
        .filter { it.isNotBlank() }.take(2)
        .joinToString("") { it.first().uppercase() }


    val fechaActual =
        remember {

            SimpleDateFormat(
                "EEEE d 'de' MMMM",
                Locale(
                    "es",
                    "CL"
                )
            )
                .format(
                    Date()
                )
                .replaceFirstChar {

                    if (
                        it.isLowerCase()
                    ) {

                        it.titlecase()

                    } else {

                        it.toString()
                    }
                }
        }


    var mensajeNotificacion
            by remember {

                mutableStateOf<String?>(
                    null
                )
            }


    val permisoNotificaciones =
        rememberLauncherForActivityResult(

            contract =
                ActivityResultContracts
                    .RequestPermission()

        ) { concedido ->

            val sugerida =
                asignaturaSugerida


            if (
                concedido &&
                sugerida != null
            ) {

                val enviada =
                    NotificationHelper
                        .mostrarRecordatorio(

                            context,

                            sugerida.asignatura
                        )


                mensajeNotificacion =

                    if (enviada) {

                        "Recordatorio enviado."

                    } else {

                        "No se pudo enviar el recordatorio."
                    }

            } else if (
                !concedido
            ) {

                mensajeNotificacion =
                    "No se concedió el permiso de notificaciones."
            }
        }


    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(
                    Paleta.Fondo
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(
                    rememberScrollState()
                )
                .padding(
                    20.dp
                )
    ) {

        // -------------------------
// PERFIL
// -------------------------

        Row(
            modifier =
                Modifier.fillMaxWidth(),

            verticalAlignment =
                Alignment.CenterVertically,

            horizontalArrangement =
                Arrangement.SpaceBetween
        ) {

            Row(
                verticalAlignment =
                    Alignment.CenterVertically,

                modifier =
                    Modifier.weight(1f)
            ) {

                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .background(
                                Color.White,
                                RoundedCornerShape(
                                    22.dp
                                )
                            )
                            .border(
                                1.dp,
                                Color.LightGray,
                                RoundedCornerShape(
                                    22.dp
                                )
                            ),

                    contentAlignment =
                        Alignment.Center
                ) {

                    Text(
                        text =
                            inicialesEstudiante,

                        color =
                            Paleta.AzulOscuro,

                        fontWeight =
                            FontWeight.Bold
                    )
                }


                Spacer(
                    Modifier.width(
                        12.dp
                    )
                )


                Column {

                    Text(
                        text =
                            fechaActual,

                        fontSize =
                            11.sp,

                        color =
                            Paleta.TextoSuave
                    )


                    Text(
                        text =
                            "¡Hola, ${nombreEstudiante.substringBefore(" ")}!",

                        fontSize =
                            22.sp,

                        fontWeight =
                            FontWeight.Bold,

                        color =
                            Paleta.Texto
                    )
                }
            }


            BotonCerrarSesion(
                navController =
                    navController,

                rutaHome =
                    "home_estudiante"
            )
        }


        Spacer(
            Modifier.height(
                20.dp
            )
        )


        // -------------------------
        // ASIGNATURAS: tarjetas originales, contenido real.
        // Una tarjeta por asignatura, con sus unidades disponibles.
        // -------------------------
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Tus asignaturas",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Paleta.Texto
            )
            TextButton(onClick = { recargaAsignaturas++ }) {
                Text("Actualizar")
            }
        }
        Spacer(Modifier.height(8.dp))

        if (cargandoAsignaturas) {
            CircularProgressIndicator(color = Paleta.Azul)
        } else if (errorAsignaturas != null) {
            Text(errorAsignaturas!!, color = Paleta.Rojo)
        } else if (unidadesDisponibles.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Paleta.Bloqueado),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null,
                        tint = Paleta.TextoSuave)
                    Spacer(Modifier.width(12.dp))
                    Text("Tu profesor todavía no te ha asignado unidades. Aquí podrás comenzar a aprender.",
                        color = Paleta.TextoSuave, fontSize = 12.sp)
                }
            }
        }

        unidadesDisponibles
            .groupBy { it.asignatura }
            .forEach { (nombreAsignatura, unidades) ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                nombreAsignatura,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Paleta.Texto,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                if (unidades.size == 1) "1 unidad" else "${unidades.size} unidades",
                                fontSize = 11.sp,
                                color = Paleta.VerdeOscuro
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        unidades.forEach { unidad ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        navController.navigate(
                                            "unidad_servidor/${unidad.idUnidad}"
                                        )
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        unidad.unidad,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Paleta.Texto
                                    )
                                    Text(
                                        "Toca para estudiar",
                                        fontSize = 11.sp,
                                        color = Paleta.TextoSuave
                                    )
                                }
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "Abrir unidad",
                                    tint = Paleta.TextoSuave
                                )
                            }
                        }
                    }
                }
            }
        Spacer(Modifier.height(16.dp))

        // -------------------------
        // RESUMEN ACADEMICO: datos reales de Gestion de Resultados.
        // Conserva la tarjeta y la paleta original de MPAZ PRO 6.
        // -------------------------
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Paleta.AzulOscuro),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Tu avance general",
                    color = Color.White,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = when {
                        cargandoProgreso -> "Consultando tu progreso…"
                        errorProgreso != null -> "Progreso no disponible"
                        totalEtapas == 0 -> "Aún no tienes actividades para completar"
                        else -> "$porcentajeAvance% completado"
                    },
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                // Solo dibujamos una barra cuando hay datos reales para medirla.
                if (!cargandoProgreso && errorProgreso == null && totalEtapas > 0) {
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { porcentajeAvance / 100f },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = Paleta.Ambar,
                        trackColor = Color.White.copy(alpha = 0.28f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "$etapasCompletadas de $totalEtapas etapas completadas",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (cargandoAsignaturas) {
                        "Consultando tus asignaturas…"
                    } else if (errorAsignaturas != null) {
                        "No se pudieron consultar tus unidades y contenidos."
                    } else {
                        val cantidadUnidades = unidadesDisponibles.size
                        val cantidadContenidos = contenidosServidor.size
                        val textoUnidades = if (cantidadUnidades == 1) "1 unidad" else "$cantidadUnidades unidades"
                        val textoContenidos = if (cantidadContenidos == 1) "1 contenido" else "$cantidadContenidos contenidos"
                        "$textoUnidades · $textoContenidos disponibles"
                    },
                    color = Color.White,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = errorProgreso ?: when {
                        cargandoProgreso -> "Cargando datos de Gestión de Resultados…"
                        totalEtapas == 0 -> "Todavía no hay contenidos o actividades para medir tu avance."
                        else -> "Completa tus contenidos y actividades para avanzar."
                    },
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // -------------------------
        // NOTIFICACIÓN
        // -------------------------

        Card(
            modifier =
                Modifier.fillMaxWidth(),

            colors =
                CardDefaults
                    .cardColors(
                        containerColor =
                            Paleta.AzulClaro
                    ),

            shape =
                RoundedCornerShape(
                    16.dp
                )
        ) {

            Column(
                modifier =
                    Modifier.padding(
                        16.dp
                    )
            ) {

                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {

                    Icon(
                        imageVector =
                            Icons.Default
                                .Notifications,

                        contentDescription =
                            null,

                        tint =
                            Paleta.Azul
                    )


                    Spacer(
                        Modifier.width(
                            10.dp
                        )
                    )


                    Column {

                        Text(
                            text =
                                "Recordatorio de estudio",

                            fontWeight =
                                FontWeight.Bold,

                            color =
                                Paleta.AzulOscuro
                        )


                        Text(
                            text =

                                if (
                                    asignaturaSugerida !=
                                    null
                                ) {

                                    "Recibe un recordatorio para continuar ${asignaturaSugerida.asignatura}."

                                } else {

                                    "Disponible al tener una unidad autorizada y asignada."
                                },

                            fontSize =
                                12.sp,

                            color =
                                Paleta.TextoSuave
                        )
                    }
                }


                Spacer(
                    Modifier.height(
                        12.dp
                    )
                )


                Button(
                    enabled =
                        asignaturaSugerida !=
                                null,

                    onClick = {

                        val sugerida =
                            asignaturaSugerida
                                ?: return@Button


                        if (
                            Build.VERSION.SDK_INT >=
                            Build.VERSION_CODES
                                .TIRAMISU
                        ) {

                            val permiso =
                                ContextCompat
                                    .checkSelfPermission(

                                        context,

                                        Manifest.permission
                                            .POST_NOTIFICATIONS
                                    )


                            if (
                                permiso ==
                                PackageManager
                                    .PERMISSION_GRANTED
                            ) {

                                val enviada =
                                    NotificationHelper
                                        .mostrarRecordatorio(

                                            context,

                                            sugerida.asignatura
                                        )


                                mensajeNotificacion =

                                    if (enviada) {

                                        "Recordatorio enviado."

                                    } else {

                                        "No se pudo enviar el recordatorio."
                                    }

                            } else {

                                permisoNotificaciones
                                    .launch(

                                        Manifest.permission
                                            .POST_NOTIFICATIONS
                                    )
                            }

                        } else {

                            val enviada =
                                NotificationHelper
                                    .mostrarRecordatorio(

                                        context,

                                        sugerida.asignatura
                                    )


                            mensajeNotificacion =

                                if (enviada) {

                                    "Recordatorio enviado."

                                } else {

                                    "No se pudo enviar el recordatorio."
                                }
                        }
                    },

                    modifier =
                        Modifier.fillMaxWidth(),

                    colors =
                        ButtonDefaults
                            .buttonColors(
                                containerColor =
                                    Paleta.Azul
                            ),

                    shape =
                        RoundedCornerShape(
                            12.dp
                        )
                ) {

                    Icon(
                        imageVector =
                            Icons.Default
                                .Notifications,

                        contentDescription =
                            null
                    )


                    Spacer(
                        Modifier.width(
                            8.dp
                        )
                    )


                    Text(
                        text =
                            "Recordarme estudiar"
                    )
                }


                mensajeNotificacion
                    ?.let { mensaje ->

                        Spacer(
                            Modifier.height(
                                8.dp
                            )
                        )


                        Text(
                            text =
                                mensaje,

                            fontSize =
                                12.sp,

                            color =
                                Paleta.TextoSuave
                        )
                    }
            }
        }


        Spacer(
            Modifier.height(
                20.dp
            )
        )

        // Consultar contenidos reales desde Node.js
        Button(
            onClick = {
                navController.navigate("contenidos_servidor")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Material de estudio")
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {
                navController.navigate("actividades_estudiante_servidor")
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Mis actividades")
        }



    }
}