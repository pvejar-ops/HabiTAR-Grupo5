package com.example.habitar.features.autoconocimiento

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MoradoHeader = Color(0xFF4E5FC6)
private val MoradoPrimario = Color(0xFF584BD6)
private val FondoPantalla = Color(0xFFF8F9FE)
private val TextoNegro = Color(0xFF1C1B1F)
private val TextoSecundario = Color(0xFF49454F)
private val GrisApoyo = Color(0xFF5F6674)

@Composable
fun ProximosPasosScreen(
    perfil: PerfilOrientacion?,
    onVolverClick: () -> Unit,
    onVolverAlMenuClick: () -> Unit,
    onIrAHerramientasClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var generando by remember { mutableStateOf(false) }
    var datosPendientes by remember { mutableStateOf<ByteArray?>(null) }

    // Android 8 y 9: selector del sistema, sin permisos de almacenamiento adicionales.
    val guardarDocumento = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val datos = datosPendientes
        datosPendientes = null
        if (uri != null && datos != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { escribirInforme(context, uri, datos) }
                    Toast.makeText(context, "PDF guardado correctamente", Toast.LENGTH_SHORT).show()
                    abrirInforme(context, uri)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    Toast.makeText(context, "No se pudo guardar el informe", Toast.LENGTH_LONG).show()
                } finally {
                    generando = false
                }
            }
        } else {
            generando = false
        }
    }

    Scaffold(
        containerColor = FondoPantalla
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Cabecera Cápsula "Próximos pasos"
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MoradoHeader,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onVolverClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "Próximos pasos",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 48.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Si quieres profundizar",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextoNegro
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Esta orientación puede ser un buen punto de partida para conversar con alguien de apoyo.",
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = TextoSecundario,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            TarjetaApoyo(
                icono = "✚",
                iconoFondo = Color(0xFFEDF0FA),
                iconoColor = MoradoHeader,
                titulo = "Servicios de apoyo de tu universidad",
                subtitulo = "Atención psicológica y orientación estudiantil (DAE / SEMDA)"
            )

            Spacer(modifier = Modifier.height(14.dp))

            TarjetaApoyo(
                icono = "⚕",
                iconoFondo = Color(0xFFF0EEFA),
                iconoColor = MoradoPrimario,
                titulo = "Profesional de salud mental",
                subtitulo = "Puedes compartir este informe orientativo en tu consulta"
            )

            Spacer(modifier = Modifier.height(14.dp))

            TarjetaApoyo(
                icono = "❀",
                iconoFondo = Color(0xFFE0F2E9),
                iconoColor = Color(0xFF3B7A57),
                titulo = "Herramientas de HabiTAR",
                subtitulo = "Meditación, Sensaciones y Organiza tu Día",
                onClick = onIrAHerramientasClick
            )

            Spacer(modifier = Modifier.height(36.dp))

            // Botón: DESCARGAR MI INFORME (Crea PDF real en el almacenamiento)
            Button(
                onClick = {
                    val perfilActual = perfil
                    if (perfilActual != null && !generando) {
                        generando = true
                        scope.launch {
                            var esperandoSelector = false
                            try {
                                val nombre = "Informe_Autoconocimiento_HabiTAR_${System.currentTimeMillis()}.pdf"
                                val datos = withContext(Dispatchers.IO) { crearInformePdf(perfilActual) }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    val uri = withContext(Dispatchers.IO) {
                                        guardarInformeDescargas(context, nombre, datos)
                                    }
                                    Toast.makeText(context, "PDF guardado en Descargas", Toast.LENGTH_SHORT).show()
                                    abrirInforme(context, uri)
                                } else {
                                    datosPendientes = datos
                                    guardarDocumento.launch(nombre)
                                    esperandoSelector = true
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                datosPendientes = null
                                Toast.makeText(context, "No se pudo generar o guardar el informe", Toast.LENGTH_LONG).show()
                            } finally {
                                if (!esperandoSelector) generando = false
                            }
                        }
                    }
                },
                enabled = perfil != null && !generando,
                colors = ButtonDefaults.buttonColors(containerColor = MoradoPrimario),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(
                    text = if (generando) "GENERANDO INFORME..." else "DESCARGAR MI INFORME (PDF)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 0.5.sp
                )
            }

            if (perfil == null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Completa y confirma ambos cuestionarios antes de descargar el informe.",
                    fontSize = 13.sp,
                    color = GrisApoyo,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Volver al menú",
                    color = MoradoPrimario,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onVolverAlMenuClick() }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// Generación local: no consulta el backend ni vuelve a calcular los resultados.
private fun crearInformePdf(perfil: PerfilOrientacion): ByteArray {
    val documento = PdfDocument()
    try {
        val informe = InformePdfHabiTAR(documento)
        informe.generar(perfil)
        return java.io.ByteArrayOutputStream().use { salida ->
            documento.writeTo(salida)
            salida.toByteArray()
        }
    } finally {
        documento.close()
    }
}

private class InformePdfHabiTAR(private val documento: PdfDocument) {
    private val ancho = 595f
    private val alto = 842f
    private val margen = 38f
    private val contenido = ancho - 2 * margen
    private val morado = AndroidColor.parseColor("#4E5FC6")
    private val negro = AndroidColor.parseColor("#1C1B1F")
    private val gris = AndroidColor.parseColor("#49454F")
    private val grisClaro = AndroidColor.parseColor("#E5E7EB")
    private val verde = AndroidColor.parseColor("#2E5A44")
    private val fondoVerde = AndroidColor.parseColor("#EDF6F2")
    private lateinit var pagina: PdfDocument.Page
    private val canvas get() = pagina.canvas
    private var numero = 0
    private var y = 0f
    private val limite = 788f
    private val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())

    private fun textoPaint(tamano: Float, color: Int, negrita: Boolean = false) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = tamano
            this.color = color
            typeface = if (negrita) Typeface.create("sans-serif", Typeface.BOLD)
            else Typeface.create("sans-serif", Typeface.NORMAL)
        }

    private fun bloque(texto: String, tamano: Float, color: Int, anchoTexto: Float,
                       negrita: Boolean = false): StaticLayout {
        return StaticLayout.Builder.obtain(texto, 0, texto.length,
            textoPaint(tamano, color, negrita), anchoTexto.toInt().coerceAtLeast(1))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setLineSpacing(2f, 1f)
            .build()
    }

    private fun dibujar(layout: StaticLayout, x: Float, arriba: Float) {
        canvas.save()
        canvas.translate(x, arriba)
        layout.draw(canvas)
        canvas.restore()
    }

    private fun rect(x: Float, arriba: Float, w: Float, h: Float, radio: Float, color: Int) {
        if (w <= 0f || h <= 0f) return
        canvas.drawRoundRect(x, arriba, x + w, arriba + h, radio, radio,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    }

    private fun linea(arriba: Float) {
        canvas.drawLine(margen, arriba, ancho - margen, arriba,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = grisClaro; strokeWidth = 1f })
    }

    private fun parrafo(texto: String, tamano: Float = 11f, color: Int = gris,
                        negrita: Boolean = false, espacio: Float = 5f) {
        val layout = bloque(texto, tamano, color, contenido, negrita)
        asegurar(layout.height + espacio)
        dibujar(layout, margen, y)
        y += layout.height + espacio
    }

    private fun abrirPagina() {
        numero++
        pagina = documento.startPage(PdfDocument.PageInfo.Builder(ancho.toInt(), alto.toInt(), numero).create())
        canvas.drawColor(AndroidColor.WHITE)
        rect(margen, 29f, contenido, 4f, 2f, morado)
        dibujar(bloque("HabiTAR", 24f, morado, contenido, true), margen, 43f)
        dibujar(bloque("Plataforma de Apoyo Estudiantil", 10f, gris, contenido), margen, 73f)
        y = 95f
        if (numero > 1) {
            parrafo("Informe de Autoconocimiento · Continuación", 13f, negro, true, 10f)
        }
    }

    private fun cerrarPagina() {
        linea(799f)
        dibujar(bloque("HabiTAR · Autoconocimiento · Prototipo de investigación", 9f, gris, contenido - 60f), margen, 810f)
        canvas.drawText("Pág. $numero", ancho - margen - 39f, 819f, textoPaint(9f, gris))
        documento.finishPage(pagina)
    }

    private fun asegurar(altura: Float) {
        if (y + altura > limite) {
            cerrarPagina()
            abrirPagina()
        }
    }

    private fun seccion(titulo: String, subtitulo: String? = null, reserva: Float = 0f) {
        val t = bloque(titulo, 14f, negro, contenido, true)
        val s = subtitulo?.let { bloque(it, 10f, gris, contenido) }
        asegurar(t.height + (s?.height ?: 0) + 10f + reserva)
        dibujar(t, margen, y)
        y += t.height + 3f
        s?.let { dibujar(it, margen, y); y += it.height + 3f }
        y += 4f
    }

    private fun alturaDimension(d: SubescalaResultado): Float {
        val t = bloque(d.titulo, 11.5f, negro, contenido - 120f, true)
        val desc = bloque(d.descripcion, 10.5f, gris, contenido - 24f)
        return 12f + maxOf(t.height.toFloat(), 18f) + 8f + 7f + 7f + desc.height + 11f
    }

    private fun dimension(d: SubescalaResultado) {
        val altura = alturaDimension(d)
        asegurar(altura + 5f)
        val color = d.nivelColorHex.toInt()
        val titulo = bloque(d.titulo, 11.5f, negro, contenido - 120f, true)
        val descripcion = bloque(d.descripcion, 10.5f, gris, contenido - 24f)
        val x = margen + 12f
        rect(margen, y, contenido, altura, 8f, AndroidColor.parseColor("#F7F8FC"))
        dibujar(titulo, x, y + 12f)
        val badgeX = ancho - margen - 12f - 88f
        rect(badgeX, y + 10f, 88f, 20f, 10f, color)
        val p = textoPaint(10f, negro, true)
        // Texto negro sobre tonos claros; blanco sobre el morado oscuro.
        if (d.nivelTexto == "Alta") p.color = AndroidColor.WHITE
        canvas.drawText(d.nivelTexto, badgeX + (88f - p.measureText(d.nivelTexto)) / 2f, y + 23.5f, p)
        val barraY = y + 12f + maxOf(titulo.height.toFloat(), 18f) + 8f
        val barraW = contenido - 24f
        rect(x, barraY, barraW, 7f, 3.5f, grisClaro)
        val progreso = if (d.progreso.isFinite()) d.progreso.coerceIn(0f, 1f) else 0f
        val colorBarra = when (d.nivelTexto) {
            "Baja" -> AndroidColor.parseColor("#607887")
            "Moderada" -> AndroidColor.parseColor("#A86A18")
            else -> color
        }
        rect(x, barraY, barraW * progreso, 7f, 3.5f, colorBarra)
        dibujar(descripcion, x, barraY + 14f)
        y += altura + 5f
    }

    fun generar(perfil: PerfilOrientacion) {
        abrirPagina()
        parrafo("Informe de Autoconocimiento", 19f, negro, true, 5f)
        parrafo("Fecha de emisión: $fecha · Sin identificadores directos", 10f, gris, espacio = 3f)
        parrafo("Prototipo de investigación · Uso de prueba", 10f, gris, espacio = 10f)
        val aviso = bloque("Este informe describe patrones de las respuestas. No constituye un diagnóstico médico ni psicológico. Las categorías Baja, Moderada y Alta y las barras son orientativas de HabiTAR; no son puntos de corte clínicos.", 11f, verde, contenido - 24f, true)
        asegurar(aviso.height + 24f)
        rect(margen, y, contenido, aviso.height + 20f, 8f, fondoVerde)
        dibujar(aviso, margen + 12f, y + 10f)
        y += aviso.height + 30f

        seccion("01. Cómo me relaciono", "Dimensiones orientativas de HabiTAR basadas en CAT-Q", alturaDimension(perfil.esfuerzoSocial) + 5f)
        dimension(perfil.esfuerzoSocial)
        dimension(perfil.cuidarMuestras)
        y += 6f
        seccion("02. Rutinas e intereses", "Dimensiones orientativas de HabiTAR basadas en RBQ-2A", alturaDimension(perfil.preferenciaPredecible) + 5f)
        dimension(perfil.preferenciaPredecible)
        dimension(perfil.movimientosRepetidos)
        y += 6f

        seccion("03. Próximos pasos", reserva = 35f)
        parrafo("Si lo deseas, puedes conversar sobre estos resultados con un profesional de salud mental o con los servicios de apoyo de tu universidad. Guarda y comparte este documento solo si tú lo decides.")
        parrafo("Apoyo en Chile: Salud Responde 600 360 7777; prevención del suicidio *4141 (desde celulares); emergencias médicas SAMU 131.", 10.5f)
        y += 5f
        seccion("04. Referencias", reserva = 34f)
        parrafo("CAT-Q: Hull et al. (2019). doi:10.1007/s10803-018-3792-6", 10f, espacio = 3f)
        parrafo("RBQ-2A: Barrett et al. (2015). doi:10.1007/s10803-015-2514-6", 10f, espacio = 3f)
        parrafo("Contactos: MINSAL (minsal.cl), Salud Responde y SAMU (samu.cl).", 9.5f, espacio = 3f)
        cerrarPagina()
    }
}

// Android 10 o superior: guardar en Descargas con MediaStore.
private fun guardarInformeDescargas(context: Context, nombre: String, datos: ByteArray): Uri {
    val resolver = context.contentResolver
    val valores = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, nombre)
        put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
        put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores)
        ?: error("No se pudo crear el archivo")
    try {
        escribirInforme(context, uri, datos)
        val publicados = resolver.update(uri, ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }, null, null)
        check(publicados > 0) { "No se pudo publicar el archivo" }
        return uri
    } catch (e: Exception) {
        runCatching { resolver.delete(uri, null, null) }
        throw e
    }
}

private fun escribirInforme(context: Context, uri: Uri, datos: ByteArray) {
    val salida = context.contentResolver.openOutputStream(uri, "w")
        ?: error("No se pudo abrir el archivo")
    salida.use { it.write(datos) }
}

private fun abrirInforme(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "PDF guardado. Puedes abrirlo desde tus archivos.", Toast.LENGTH_LONG).show()
    }
}

@Composable
private fun TarjetaApoyo(
    icono: String,
    iconoFondo: Color,
    iconoColor: Color,
    titulo: String,
    subtitulo: String,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconoFondo),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = icono,
                    fontSize = 20.sp,
                    color = iconoColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextoNegro
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitulo,
                    fontSize = 13.sp,
                    color = GrisApoyo,
                    lineHeight = 18.sp
                )
            }
        }
    }
}