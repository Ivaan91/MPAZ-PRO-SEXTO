package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
import kotlinx.coroutines.launch

@Composable
fun PantallaHomeDocente(navController: NavHostController) {
    val scope = rememberCoroutineScope()
    val nombre = SesionActual.nombre?.trim().orEmpty()
    val primerNombre = nombre.substringBefore(" ").ifBlank { "Docente" }
    val iniciales = nombre.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "D" }

    var asignatura by remember { mutableStateOf<String?>(null) }
    var unidades by remember { mutableStateOf<List<UnidadPropiaApi>>(emptyList()) }
    var actividades by remember { mutableStateOf<List<ActividadAcademicaApi>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    suspend fun cargarResumen() {
        val token = SesionActual.token ?: throw IllegalStateException("Sesión no disponible")
        val auth = "Bearer $token"
        // Se usan exclusivamente las consultas reales del microservicio Académico.
        asignatura = RetrofitClient.academicoApi.obtenerCatalogos(auth).asignaturas.singleOrNull()?.nombre
        unidades = RetrofitClient.academicoApi.obtenerMisUnidades(auth).unidades
        actividades = RetrofitClient.academicoApi.obtenerMisActividades(auth).actividades
    }

    LaunchedEffect(Unit) {
        try {
            cargarResumen()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = "No se pudo cargar el resumen académico. Revisa la conexión con el servidor."
        } finally {
            cargando = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paleta.Fondo)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        // Encabezado original del Docente: avatar ámbar y cierre de sesión.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(36.dp).background(
                        Paleta.AmbarClaro, RoundedCornerShape(22.dp)
                    ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(iniciales, color = Paleta.AmbarOscuro, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(asignatura ?: "Vista docente", fontSize = 11.sp, color = Paleta.TextoSuave)
                    Text(
                        "Hola, $primerNombre",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Paleta.Texto
                    )
                }
            }
            BotonCerrarSesion(navController = navController, rutaHome = "home_docente")
        }

        Spacer(Modifier.height(12.dp))

        // Conservamos la tarjeta azul original, pero reemplazamos los porcentajes simulados.
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Paleta.AzulOscuro),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("Resumen académico", color = Color.White, fontSize = 13.sp)
                Text(
                    if (cargando) "…" else "${unidades.size} unidades",
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${unidades.count { it.estado == "AUTORIZADA" }} autorizadas",
                        color = Color.White, fontSize = 12.sp
                    )
                    Text(
                        "${unidades.count { it.estado == "EN_REVISION" }} en revisión",
                        color = Color.White, fontSize = 12.sp
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (actividades.size == 1) "1 actividad creada · Datos del servidor"
                    else "${actividades.size} actividades creadas · Datos del servidor",
                    color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        BotonActualizarMPAZ(
            texto = "Actualizar resumen",
            enabled = !cargando,
            onClick = {
                scope.launch {
                    cargando = true
                    error = null
                    try {
                        cargarResumen()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        error = "No fue posible actualizar los datos."
                    } finally {
                        cargando = false
                    }
                }
            }
        )

        if (cargando) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = Paleta.RojoOscuro, fontSize = 12.sp)
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { navController.navigate("crear_unidad_servidor") },
            enabled = !cargando && asignatura != null,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Paleta.Azul)
        ) { Text("+ Crear unidad", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(16.dp))
        Text("Mis unidades", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Paleta.Texto)
        if (!cargando && error == null && unidades.isEmpty()) {
            Text("Aún no tienes unidades. Crea tu primera unidad para comenzar.", color = Paleta.TextoSuave)
        }
        unidades.take(3).forEach { unidad ->
            TarjetaInteriorMPAZ(Modifier.padding(top = 6.dp)) {
                Text(unidad.titulo, color = Paleta.Texto, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                EtiquetaEstadoMPAZ(unidad.estado)
            }
        }
        TextButton(onClick = { navController.navigate("mis_unidades_servidor") }) { Text("Ver mis unidades y correcciones") }
        Text("Preparar y publicar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Paleta.Texto)
        Spacer(Modifier.height(8.dp))
        AccesoDocenteOriginal("1. Preparar contenidos", "Agrega material de estudio.", Paleta.AzulClaro, Paleta.AzulOscuro, Icons.Default.MenuBook) { navController.navigate("crear_contenido_servidor") }
        AccesoDocenteOriginal("2. Crear actividades", "Preguntas, alternativas e intentos.", Paleta.AmbarClaro, Paleta.AmbarOscuro, Icons.Default.Settings) { navController.navigate("actividades_docente_servidor") }
        AccesoDocenteOriginal("3. Enviar a UTP", "Envía la unidad desde el editor de contenidos.", Paleta.AzulClaro, Paleta.AzulOscuro, Icons.Default.MenuBook) { navController.navigate("crear_contenido_servidor") }
        AccesoDocenteOriginal("4. Asignar unidades", "Solo unidades autorizadas por UTP.", Paleta.AzulClaro, Paleta.AzulOscuro, Icons.Default.MenuBook) { navController.navigate("asignaciones_servidor") }
        Text("Seguimiento", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Paleta.Texto)
        Spacer(Modifier.height(8.dp))
        AccesoDocenteOriginal("Resultados e informes", "Consulta y descarga informes pedagógicos.", Paleta.AmbarClaro, Paleta.AmbarOscuro, Icons.Default.MenuBook) { navController.navigate("lista_informes") }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AccesoDocenteOriginal(
    titulo: String,
    descripcion: String,
    fondo: Color,
    color: Color,
    icono: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = fondo),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).background(Color.White, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icono, contentDescription = null, tint = color)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
                Text(descripcion, fontSize = 12.sp, color = Paleta.TextoSuave)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = "Abrir", tint = color)
        }
    }
}