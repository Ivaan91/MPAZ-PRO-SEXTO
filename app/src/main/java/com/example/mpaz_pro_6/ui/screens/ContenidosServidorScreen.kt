
package com.example.mpaz_pro_6.ui.screens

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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.mpaz_pro_6.ui.theme.Paleta
import com.example.mpaz_pro_6.viewmodel.ContenidosServidorViewModel

@Composable
fun PantallaContenidosServidor(
    navController: NavHostController,
    viewModel: ContenidosServidorViewModel = viewModel()
) {

    val estado by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.cargar()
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

        EncabezadoInteriorMPAZ(
            navController,
            titulo = "Contenidos autorizados",
            descripcion = "Material educativo que UTP autorizó y el docente te asignó.",
            rol = "ESTUDIANTE"
        )

        Spacer(Modifier.height(18.dp))

        SeccionInteriorMPAZ(
            "Tus contenidos",
            "Información recuperada desde Gestión Académica"
        )

        if (estado.cargando) {

            CircularProgressIndicator(
                color = Paleta.Azul
            )

        } else {

            // Mostrar progreso general de los contenidos
            if (estado.progresoDisponible) {

                val total = estado.contenidos.size

                val completados =
                    estado.contenidos.count {
                        it.idContenido in estado.completados
                    }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    )
                ) {

                    Column(
                        Modifier.padding(16.dp)
                    ) {

                        Text(
                            "Tu progreso",
                            fontWeight = FontWeight.Bold,
                            color = Paleta.Texto
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            "$completados de $total contenidos completados",
                            color = Paleta.TextoSuave
                        )

                        Spacer(Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = {
                                if (total > 0) {
                                    completados.toFloat() /
                                            total.toFloat()
                                } else {
                                    0f
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = Paleta.Azul,
                            trackColor = Paleta.AzulClaro
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
            }

            // Mostrar errores y permitir reintentar
            estado.error?.let { error ->

                AvisoInteriorMPAZ(
                    error,
                    esError = true
                )

                TextButton(
                    onClick = {
                        viewModel.cargar()
                    },
                    enabled =
                        estado.guardandoContenido == null
                ) {

                    Text("Reintentar")
                }

                Spacer(Modifier.height(8.dp))
            }

            estado.mensaje?.let { mensaje ->

                Text(
                    mensaje,
                    color = Paleta.AzulOscuro,
                    fontWeight = FontWeight.Medium
                )

                Spacer(Modifier.height(12.dp))
            }

            if (
                estado.contenidos.isEmpty() &&
                estado.error == null
            ) {

                AvisoInteriorMPAZ(
                    "Todavía no tienes contenidos autorizados y asignados."
                )
            }

            estado.contenidos.forEach { contenido ->

                key(contenido.idContenido) {

                    var expandido by remember {
                        mutableStateOf(false)
                    }

                    val completado =
                        contenido.idContenido in
                                estado.completados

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
                                contenido.asignatura,
                                color = Paleta.AzulOscuro,
                                style = MaterialTheme
                                    .typography.labelLarge
                            )

                            Spacer(Modifier.height(4.dp))

                            Text(
                                "Unidad: ${contenido.unidad}",
                                color = Paleta.TextoSuave,
                                style = MaterialTheme
                                    .typography.bodySmall
                            )

                            Spacer(Modifier.height(12.dp))

                            Text(
                                contenido.titulo,
                                style = MaterialTheme
                                    .typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Paleta.Texto
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                contenido.explicacion,
                                color = Paleta.Texto,
                                fontSize = 14.sp,
                                lineHeight = 22.sp,
                                maxLines =
                                    if (expandido)
                                        Int.MAX_VALUE
                                    else 5,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (
                                contenido.explicacion.length > 200
                            ) {

                                TextButton(
                                    onClick = {
                                        expandido = !expandido
                                    }
                                ) {

                                    Text(
                                        if (expandido)
                                            "Mostrar menos"
                                        else
                                            "Leer explicación completa",

                                        color = Paleta.AzulOscuro
                                    )
                                }
                            }

                            if (
                                expandido ||
                                contenido.explicacion.length <= 200
                            ) {

                                contenido.ejemplo?.let {

                                    Spacer(
                                        Modifier.height(10.dp)
                                    )

                                    Card(
                                        colors =
                                            CardDefaults.cardColors(
                                                containerColor =
                                                    Paleta.AzulClaro
                                            )
                                    ) {

                                        Text(
                                            "Ejemplo: $it",
                                            Modifier.padding(12.dp),
                                            color =
                                                Paleta.AzulOscuro
                                        )
                                    }
                                }

                                contenido.ideaClave?.let {

                                    Spacer(
                                        Modifier.height(10.dp)
                                    )

                                    Card(
                                        colors =
                                            CardDefaults.cardColors(
                                                containerColor =
                                                    Paleta.AmbarClaro
                                            )
                                    ) {

                                        Text(
                                            "Idea clave: $it",
                                            Modifier.padding(12.dp),
                                            color =
                                                Paleta.AmbarOscuro
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Text(
                                "OA: ${contenido.objetivo}",
                                color = Paleta.TextoSuave,
                                style = MaterialTheme
                                    .typography.bodySmall
                            )

                            Spacer(Modifier.height(14.dp))

                            // Registrar progreso en el backend
                            if (completado) {

                                Surface(
                                    modifier =
                                        Modifier.fillMaxWidth(),

                                    color = Color(0xFFE8F5E9),

                                    shape =
                                        RoundedCornerShape(12.dp)
                                ) {

                                    Text(
                                        "Contenido completado",
                                        modifier =
                                            Modifier.padding(14.dp),

                                        color = Color(0xFF2E7D32),

                                        fontWeight =
                                            FontWeight.Medium
                                    )
                                }

                            } else {

                                Button(

                                    onClick = {

                                        viewModel.completarContenido(
                                            contenido.idContenido
                                        )
                                    },

                                    enabled =
                                        estado.progresoDisponible &&
                                                estado.guardandoContenido == null,

                                    modifier =
                                        Modifier.fillMaxWidth(),

                                    shape =
                                        RoundedCornerShape(12.dp),

                                    colors =
                                        ButtonDefaults.buttonColors(
                                            containerColor =
                                                Paleta.Azul
                                        )
                                ) {

                                    Text(
                                        if (
                                            estado.guardandoContenido ==
                                            contenido.idContenido
                                        )
                                            "Guardando..."
                                        else
                                            "Marcar como completado"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
