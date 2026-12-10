package com.example.mpaz_pro_6

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavType
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.mpaz_pro_6.data.AppDatabase
import com.example.mpaz_pro_6.data.UsuarioDao
import com.example.mpaz_pro_6.network.SesionActual
import com.example.mpaz_pro_6.model.Etapa
import com.example.mpaz_pro_6.model.GestionAcademicaRepository
import com.example.mpaz_pro_6.model.ProgresoRepository
import com.example.mpaz_pro_6.ui.screens.*
import com.example.mpaz_pro_6.ui.theme.MPAZPRO6Theme


class MainActivity : ComponentActivity() {

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {

        super.onCreate(
            savedInstanceState
        )


        // -------------------------
        // BASE DE DATOS ROOM
        // -------------------------

        val db =
            AppDatabase
                .getDatabase(this)


        val usuarioDao =
            db.usuarioDao()


        // -------------------------
        // PERSISTENCIA LOCAL
        // -------------------------

        /*
         * Cargamos el progreso,
         * intentos y configuración
         * docente guardados.
         */
        ProgresoRepository
            .inicializar(this)


        /*
         * Cargamos autorizaciones
         * UTP y estados de informes.
         */
        GestionAcademicaRepository
            .inicializar(this)


        // -------------------------
        // BARRAS DEL SISTEMA
        // -------------------------

        enableEdgeToEdge(

            statusBarStyle =
                SystemBarStyle.light(

                    android.graphics
                        .Color.TRANSPARENT,

                    android.graphics
                        .Color.TRANSPARENT
                ),

            navigationBarStyle =
                SystemBarStyle.light(

                    android.graphics
                        .Color.TRANSPARENT,

                    android.graphics
                        .Color.TRANSPARENT
                )
        )


        // -------------------------
        // INTERFAZ
        // -------------------------

        setContent {

            MPAZPRO6Theme {

                AppNavigation(
                    usuarioDao
                )
            }
        }
    }
}


@Composable
fun AppNavigation(
    usuarioDao: UsuarioDao
) {

    val navController =
        rememberNavController()


    NavHost(

        navController =
            navController,

        startDestination =
            "login",


        // -------------------------
        // AVANZAR
        // -------------------------

        enterTransition = {

            fadeIn(
                animationSpec =
                    tween(
                        durationMillis =
                            250
                    )
            ) +

                    slideIntoContainer(

                        towards =
                            AnimatedContentTransitionScope
                                .SlideDirection
                                .Start,

                        animationSpec =
                            tween(
                                durationMillis =
                                    300
                            )
                    )
        },


        exitTransition = {

            fadeOut(
                animationSpec =
                    tween(
                        durationMillis =
                            200
                    )
            ) +

                    slideOutOfContainer(

                        towards =
                            AnimatedContentTransitionScope
                                .SlideDirection
                                .Start,

                        animationSpec =
                            tween(
                                durationMillis =
                                    300
                            )
                    )
        },


        // -------------------------
        // VOLVER
        // -------------------------

        popEnterTransition = {

            fadeIn(
                animationSpec =
                    tween(
                        durationMillis =
                            250
                    )
            ) +

                    slideIntoContainer(

                        towards =
                            AnimatedContentTransitionScope
                                .SlideDirection
                                .End,

                        animationSpec =
                            tween(
                                durationMillis =
                                    300
                            )
                    )
        },


        popExitTransition = {

            fadeOut(
                animationSpec =
                    tween(
                        durationMillis =
                            200
                    )
            ) +

                    slideOutOfContainer(

                        towards =
                            AnimatedContentTransitionScope
                                .SlideDirection
                                .End,

                        animationSpec =
                            tween(
                                durationMillis =
                                    300
                            )
                    )
        }

    ) {


        // =========================
        // LOGIN
        // =========================

        composable(
            route =
                "login"
        ) {

            PantallaLogin(
                navController,
                usuarioDao
            )
        }


        // =========================
        // ESTUDIANTE
        // =========================

        composable(
            route =
                "home_estudiante"
        ) {

            RutaProtegida(navController, "Estudiante") {
                PantallaHomeEstudiante(
                    navController
                )
            }
        }

        composable(route = "contenidos_servidor") {
            RutaProtegida(navController, "Estudiante") {
                PantallaContenidosServidor(navController)
            }
        }

        composable(route = "actividades_estudiante_servidor?actividadId={actividadId}", arguments = listOf(navArgument("actividadId") { type = NavType.IntType; defaultValue = 0 })) { entrada ->
            RutaProtegida(navController, "Estudiante") {
                PantallaActividadesEstudiante(navController, actividadId = entrada.arguments?.getInt("actividadId") ?: 0)
            }
        }

        composable(
            route = "unidad_servidor/{unidadId}",
            arguments = listOf(
                navArgument("unidadId") {
                    type = NavType.IntType
                }
            )
        ) { entrada ->

            RutaProtegida(navController, "Estudiante") {

                PantallaDetalleUnidadServidor(
                    navController = navController,
                    idUnidad = entrada.arguments
                        ?.getInt("unidadId") ?: 0
                )
            }
        }

        composable(

            route =
                "detalle_unidad/{asignaturaId}",

            arguments =
                listOf(

                    navArgument(
                        "asignaturaId"
                    ) {

                        type =
                            NavType.StringType
                    }
                )

        ) { entrada ->


            RutaProtegida(navController, "Estudiante") {
                PantallaDetalleUnidad(

                    navController,

                    entrada.arguments
                        ?.getString(
                            "asignaturaId"
                        )
                        ?: "3"
                )
            }
        }


        composable(

            route =
                "contenido/{asignaturaId}/{indice}",

            arguments =
                listOf(

                    navArgument(
                        "asignaturaId"
                    ) {

                        type =
                            NavType.StringType
                    },


                    navArgument(
                        "indice"
                    ) {

                        type =
                            NavType.IntType
                    }
                )

        ) { entrada ->


            RutaProtegida(navController, "Estudiante") {
                PantallaContenido(

                    navController,

                    entrada.arguments
                        ?.getString(
                            "asignaturaId"
                        )
                        ?: "3",

                    entrada.arguments
                        ?.getInt(
                            "indice"
                        )
                        ?: 0
                )
            }
        }


        composable(

            route =
                "quiz/{asignaturaId}/{etapa}",

            arguments =
                listOf(

                    navArgument(
                        "asignaturaId"
                    ) {

                        type =
                            NavType.StringType
                    },


                    navArgument(
                        "etapa"
                    ) {

                        type =
                            NavType.StringType
                    }
                )

        ) { entrada ->


            RutaProtegida(navController, "Estudiante") {
                PantallaQuiz(

                    navController,

                    entrada.arguments
                        ?.getString(
                            "asignaturaId"
                        )
                        ?: "3",

                    Etapa.desdeRuta(

                        entrada.arguments
                            ?.getString(
                                "etapa"
                            )
                            ?: ""
                    )
                )
            }
        }


        composable(

            route =
                "resultado/{asignaturaId}/{etapa}",

            arguments =
                listOf(

                    navArgument(
                        "asignaturaId"
                    ) {

                        type =
                            NavType.StringType
                    },


                    navArgument(
                        "etapa"
                    ) {

                        type =
                            NavType.StringType
                    }
                )

        ) { entrada ->


            RutaProtegida(navController, "Estudiante") {
                PantallaResultadoPrueba(

                    navController,

                    entrada.arguments
                        ?.getString(
                            "asignaturaId"
                        )
                        ?: "3",

                    Etapa.desdeRuta(

                        entrada.arguments
                            ?.getString(
                                "etapa"
                            )
                            ?: ""
                    )
                )
            }
        }


        // =========================
        // DOCENTE
        // =========================

        composable(
            route =
                "home_docente"
        ) {

            RutaProtegida(navController, "Docente") {
                PantallaHomeDocente(
                    navController
                )
            }
        }

        composable(route = "crear_contenido_servidor?unidadId={unidadId}", arguments = listOf(navArgument("unidadId") { type = NavType.IntType; defaultValue = 0 })) { entrada ->
            RutaProtegida(navController, "Docente") {
                PantallaCrearContenidoServidor(navController, entrada.arguments?.getInt("unidadId") ?: 0)
            }
        }

        composable(route = "mis_unidades_servidor?unidadId={unidadId}", arguments = listOf(navArgument("unidadId") { type = NavType.IntType; defaultValue = 0 })) { entrada ->
            RutaProtegida(navController, "Docente") {
                PantallaMisUnidadesServidor(navController, entrada.arguments?.getInt("unidadId") ?: 0)
            }
        }

        composable(route = "asignaciones_servidor?unidadId={unidadId}", arguments = listOf(navArgument("unidadId") { type = NavType.IntType; defaultValue = 0 })) { entrada ->
            RutaProtegida(navController, "Docente") {
                PantallaAsignacionesServidor(navController, entrada.arguments?.getInt("unidadId") ?: 0)
            }
        }

        composable(route = "actividades_docente_servidor?unidadId={unidadId}", arguments = listOf(navArgument("unidadId") { type = NavType.IntType; defaultValue = 0 })) { entrada ->
            RutaProtegida(navController, "Docente") {
                PantallaActividadesDocente(navController, entrada.arguments?.getInt("unidadId") ?: 0)
            }
        }

        composable(route = "crear_unidad_servidor") {
            RutaProtegida(navController, "Docente") {
                PantallaCrearUnidadServidor(navController)
            }
        }

        composable(
            route =
                "configuracion_unidad"
        ) {

            RutaProtegida(navController, "Docente") {
                PantallaConfiguracionUnidad(
                    navController
                )
            }
        }


        composable(
            route = "lista_informes"
        ) {
            RutaProtegida(navController, "Docente") {
                PantallaListaInformes(navController)
            }
        }




        // =========================
        // UTP
        // =========================

        composable(
            route =
                "home_utp"
        ) {

            RutaProtegida(navController, "UTP") {
                PantallaHomeUTP(
                    navController
                )
            }
        }

        composable(route = "revision_utp_servidor") {
            RutaProtegida(navController, "UTP") {
                PantallaRevisionUtpServidor(navController)
            }
        }
    }
}

// Comprueba la sesion de Android antes de mostrar una pantalla protegida.
// La autorizacion definitiva de cada API debe realizarla el backend.
@Composable
private fun RutaProtegida(
    navController: NavHostController,
    rolPermitido: String,
    contenido: @Composable () -> Unit
) {
    val autorizado = !SesionActual.token.isNullOrBlank() &&
            SesionActual.rol == rolPermitido

    if (autorizado) {
        contenido()
    } else {
        // No se dibuja el contenido de la ruta sin autorizacion.
        LaunchedEffect(navController, rolPermitido) {
            navController.navigate("login") {
                // Limpia las pantallas anteriores, incluso si se llego
                // a este destino mediante una navegacion no prevista.
                popUpTo(navController.graph.id) {
                    inclusive = false
                }
                launchSingleTop = true
            }
        }
    }
}