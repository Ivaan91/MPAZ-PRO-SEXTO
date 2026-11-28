package com.example.mpaz_pro_6.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.network.ContenidoAcademico
import com.example.mpaz_pro_6.network.RetrofitClient
import com.example.mpaz_pro_6.network.SesionActual
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

@Composable
fun PantallaContenidosServidor(
    navController: NavHostController
) {
    var contenidos by remember {
        mutableStateOf<List<ContenidoAcademico>>(emptyList())
    }

    var cargando by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    // Consultar los contenidos al abrir la pantalla
    LaunchedEffect(Unit) {

        val token = SesionActual.token

        if (token.isNullOrBlank()) {
            error = "No existe una sesión activa."
            cargando = false
            return@LaunchedEffect
        }

        try {
            val respuesta =
                RetrofitClient.academicoApi
                    .obtenerContenidosAutorizados(
                        "Bearer $token"
                    )

            contenidos = respuesta.contenidos

        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            error = when (e.code()) {
                401 -> "Tu sesión ha vencido."
                403 -> "No tienes permisos para consultar contenidos."
                else -> "Error del servidor: ${e.code()}"
            }
        } catch (e: IOException) {
            error = "No se pudo conectar con el servidor académico."
        } catch (e: Exception) {
            error = "Ocurrió un error al cargar los contenidos."
        } finally {
            cargando = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "Contenidos autorizados",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(Modifier.height(12.dp))

        Button(
            onClick = { navController.popBackStack() }
        ) {
            Text("Volver")
        }

        Spacer(Modifier.height(16.dp))

        when {
            cargando -> CircularProgressIndicator()

            error != null -> Text(
                text = error!!,
                color = MaterialTheme.colorScheme.error
            )

            contenidos.isEmpty() -> Text(
                "Todavía no hay contenidos autorizados."
            )

            else -> {
                contenidos.forEach { contenido ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = contenido.asignatura,
                                style = MaterialTheme.typography.labelLarge
                            )

                            Text("Unidad: ${contenido.unidad}")

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = contenido.titulo,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(contenido.explicacion)

                            contenido.ejemplo?.let {
                                Spacer(Modifier.height(8.dp))
                                Text("Ejemplo: $it")
                            }

                            contenido.ideaClave?.let {
                                Spacer(Modifier.height(8.dp))
                                Text("Idea clave: $it")
                            }

                            Spacer(Modifier.height(8.dp))
                            Text("OA: ${contenido.objetivo}")
                        }
                    }
                }
            }
        }
    }
}