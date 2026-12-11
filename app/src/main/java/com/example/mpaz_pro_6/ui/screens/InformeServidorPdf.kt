package com.example.mpaz_pro_6.ui.screens

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.mpaz_pro_6.network.InformePedagogicoApi
import com.example.mpaz_pro_6.ui.theme.Paleta
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.Normalizer

@Composable
fun BotonDescargarInformeServidor(
    informe: InformePedagogicoApi,
    habilitado: Boolean = true
) {

    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    var mensaje by remember {
        mutableStateOf<String?>(null)
    }

    var error by remember {
        mutableStateOf(false)
    }

    var guardando by remember {
        mutableStateOf(false)
    }

    var informePendiente by remember {
        mutableStateOf<InformePedagogicoApi?>(null)
    }

    val lanzador = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/pdf"
        )
    ) { uri ->

        val datos = informePendiente
        informePendiente = null

        if (uri == null || datos == null) {

            mensaje = "Descarga cancelada."
            error = false
            guardando = false

        } else {

            scope.launch {

                try {

                    withContext(Dispatchers.IO) {

                        val bytes =
                            InformeServidorPdf.generar(datos)

                        val salida = contexto.contentResolver
                            .openOutputStream(uri, "w")
                            ?: throw IllegalStateException(
                                "No se pudo abrir el archivo"
                            )

                        salida.use {
                            it.write(bytes)
                        }
                    }

                    mensaje = "Informe guardado correctamente en PDF."
                    error = false

                } catch (e: CancellationException) {

                    throw e

                } catch (e: Exception) {

                    mensaje = "No se pudo guardar el informe."
                    error = true

                } finally {

                    guardando = false
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        OutlinedButton(

            enabled = habilitado && !guardando,

            onClick = {

                mensaje = null
                error = false
                guardando = true
                informePendiente = informe

                val asignatura = Normalizer.normalize(
                    informe.asignatura,
                    Normalizer.Form.NFD
                )
                    .replace(Regex("\\p{M}+"), "")
                    .replace(Regex("[^A-Za-z0-9]+"), "_")
                    .take(30)

                try {

                    lanzador.launch(
                        "Informe_${asignatura}_${informe.idEstudiante}_${informe.idUnidad}.pdf"
                    )

                } catch (e: Exception) {

                    informePendiente = null
                    guardando = false
                    error = true
                    mensaje = "No se pudo abrir el selector de archivos."
                }
            },

            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),

            shape = RoundedCornerShape(12.dp),

            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Paleta.AzulOscuro
            )
        ) {

            Text(
                if (guardando)
                    "Guardando informe..."
                else
                    "Descargar informe (PDF)"
            )
        }

        mensaje?.let {

            Spacer(Modifier.height(8.dp))

            AvisoInteriorMPAZ(
                texto = it,
                esError = error,
                exito = !error && it.startsWith("Informe guardado")
            )
        }
    }
}

object InformeServidorPdf {

    fun generar(
        informe: InformePedagogicoApi
    ): ByteArray {

        val pdf = EscritorInformeServidor()

        try {

            pdf.titulo("MPAZ PRO 6.º")
            pdf.parrafo("Informe pedagógico")
            pdf.parrafo("Escuela Escritora Marcela Paz")

            pdf.seccion("Datos del informe")

            pdf.campo("Estudiante", informe.estudiante)

            pdf.campo(
                "Curso",
                informe.curso ?: "Sin registro"
            )

            pdf.campo("Asignatura", informe.asignatura)
            pdf.campo("Unidad", informe.unidad)

            pdf.campo(
                "Fecha de generación",
                fechaVisibleMPAZ(informe.fechaGeneracion)
            )

            pdf.campo(
                "Estado",
                if (informe.estado == "VALIDADO")
                    "Validado por el docente"
                else
                    "Pendiente de validación"
            )

            informe.fechaValidacion?.let {

                pdf.campo("Fecha de validación", fechaVisibleMPAZ(it))
            }

            pdf.seccion("Resumen de resultados")

            pdf.barra(
                "Rendimiento general",
                informe.rendimiento.toInt()
            )

            pdf.campo(
                "Actividades realizadas",
                "${informe.actividadesRealizadas} de ${informe.totalActividades}"
            )

            pdf.campo(
                "Respuestas correctas",
                "${informe.respuestasCorrectas} de ${informe.totalPreguntas}"
            )

            pdf.campo(
                "Respuestas incorrectas",
                "${informe.totalPreguntas - informe.respuestasCorrectas}"
            )

            pdf.seccion("Rendimiento por actividad")

            informe.actividades.forEach { actividad ->

                pdf.barra(
                    actividad.titulo,
                    actividad.porcentaje.toInt()
                )

                pdf.parrafo(
                    "Intento ${actividad.numeroIntento}: " +
                            "${actividad.respuestasCorrectas} de " +
                            "${actividad.totalPreguntas} respuestas correctas."
                )
            }

            pdf.seccion("Objetivos de aprendizaje")

            informe.objetivos.forEach { objetivo ->

                pdf.barra(
                    objetivo.objetivo,
                    objetivo.porcentaje.toInt()
                )

                pdf.parrafo(
                    "${objetivo.respuestasCorrectas} de " +
                            "${objetivo.totalPreguntas} respuestas correctas."
                )
            }

            pdf.seccion("Fortalezas")

            if (informe.fortalezas.isEmpty()) {

                pdf.parrafo(
                    "No se identificaron objetivos evaluados con un logro del 70% o superior."
                )

            } else {

                informe.fortalezas.forEach {
                    pdf.parrafo("• $it")
                }
            }

            pdf.seccion("Aspectos por reforzar")

            if (informe.aspectosRefuerzo.isEmpty()) {

                pdf.parrafo(
                    "No se identificaron objetivos evaluados con logro inferior al 70%."
                )

            } else {

                informe.aspectosRefuerzo.forEach {
                    pdf.parrafo("• $it")
                }
            }

            pdf.seccion("Consideraciones")

            pdf.parrafo(
                "Los resultados se obtienen del último intento realizado en cada actividad."
            )

            pdf.parrafo(
                "Informe generado mediante reglas a partir de los resultados registrados en el servidor."
            )

            pdf.parrafo(
                "Este documento no constituye un diagnóstico."
            )

            if (informe.estado != "VALIDADO") {

                pdf.parrafo(
                    "El informe requiere revisión y validación del docente."
                )
            }

            return pdf.obtenerBytes()

        } finally {

            pdf.cerrar()
        }
    }
}

private class EscritorInformeServidor {

    private val documento = PdfDocument()

    private var pagina: PdfDocument.Page? = null
    private var numeroPagina = 0
    private var y = 36f

    private val margen = 36f
    private val ancho = 595
    private val alto = 842

    private val pintura = Paint(
        Paint.ANTI_ALIAS_FLAG
    )

    init {
        nuevaPagina()
    }

    private fun nuevaPagina() {

        cerrarPagina()

        numeroPagina++

        val informacion =
            PdfDocument.PageInfo.Builder(
                ancho,
                alto,
                numeroPagina
            ).create()

        pagina = documento.startPage(informacion)

        y = margen
    }

    private fun cerrarPagina() {

        val actual = pagina ?: return

        pintura.color = 0xFF64748B.toInt()
        pintura.textSize = 10f
        pintura.isFakeBoldText = false

        actual.canvas.drawText(
            "MPAZ PRO 6.º · Datos ficticios · Página $numeroPagina",
            margen,
            alto - 28f,
            pintura
        )

        documento.finishPage(actual)

        pagina = null
    }

    private fun asegurarEspacio(
        altura: Float
    ) {

        if (y + altura > alto - 48f) {

            nuevaPagina()
        }
    }

    private fun escribir(
        texto: String,
        tamano: Float,
        color: Int,
        negrita: Boolean
    ) {

        var pendiente = texto
            .replace("\n", " ")
            .trim()

        val anchoDisponible =
            ancho - 2 * margen

        while (pendiente.isNotEmpty()) {

            asegurarEspacio(tamano + 6f)

            pintura.textSize = tamano
            pintura.color = color
            pintura.isFakeBoldText = negrita

            val cantidad = pintura.breakText(
                pendiente,
                true,
                anchoDisponible,
                null
            ).coerceAtLeast(1)

            var corte = cantidad

            if (cantidad < pendiente.length) {

                val ultimoEspacio =
                    pendiente.lastIndexOf(
                        ' ',
                        cantidad - 1
                    )

                if (ultimoEspacio > 0) {
                    corte = ultimoEspacio
                }
            }

            val linea = pendiente
                .substring(0, corte)
                .trim()

            y += tamano + 3f

            pagina!!.canvas.drawText(
                linea,
                margen,
                y,
                pintura
            )

            pendiente = pendiente
                .substring(corte)
                .trimStart()
        }
    }

    fun titulo(texto: String) {

        escribir(
            texto,
            24f,
            0xFF1E3A8A.toInt(),
            true
        )
    }

    fun seccion(texto: String) {

        asegurarEspacio(45f)

        y += 10f

        escribir(
            texto,
            15f,
            0xFF1E3A8A.toInt(),
            true
        )
    }

    fun parrafo(texto: String) {

        escribir(
            texto,
            11f,
            0xFF1F2937.toInt(),
            false
        )

        y += 2f
    }

    fun campo(
        nombre: String,
        valor: String
    ) {

        parrafo("$nombre: $valor")
    }

    fun barra(
        nombre: String,
        porcentaje: Int
    ) {

        val valor = porcentaje.coerceIn(0, 100)

        asegurarEspacio(45f)

        escribir(
            "$nombre: $valor%",
            12f,
            0xFF1F2937.toInt(),
            true
        )

        asegurarEspacio(18f)

        val anchoBarra = ancho - 2 * margen

        y += 6f

        pintura.color = 0xFFE5E7EB.toInt()

        pagina!!.canvas.drawRoundRect(
            margen,
            y,
            margen + anchoBarra,
            y + 8f,
            4f,
            4f,
            pintura
        )

        pintura.color = when {

            valor >= 70 -> 0xFF16A34A.toInt()

            valor >= 50 -> 0xFFF59E0B.toInt()

            else -> 0xFFDC2626.toInt()
        }

        if (valor > 0) {

            pagina!!.canvas.drawRoundRect(
                margen,
                y,
                margen + anchoBarra * valor / 100f,
                y + 8f,
                4f,
                4f,
                pintura
            )
        }

        y += 15f
    }

    fun obtenerBytes(): ByteArray {

        cerrarPagina()

        return ByteArrayOutputStream().use {

            documento.writeTo(it)

            it.toByteArray()
        }
    }

    fun cerrar() {

        cerrarPagina()
        documento.close()
    }
}