package com.example.habitar.features.autoconocimiento

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.habitar.BuildConfig
import com.example.habitar.data.ScreeningApiService
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private val MoradoHeader = Color(0xFF4E5FC6)
private val MoradoPrimario = Color(0xFF584BD6)
private val FondoPantalla = Color(0xFFF8F9FE)
private val TextoNegro = Color(0xFF1C1B1F)
private val TextoSecundario = Color(0xFF49454F)
private val GrisApoyo = Color(0xFF5F6674)
private val VerdeDisclaimerFondo = Color(0xFFEDF6F2)
private val VerdeDisclaimerBarra = Color(0xFF6C9A8B)
private val VerdeDisclaimerTexto = Color(0xFF2E5A44)
private val VerdeIconoFondo = Color(0xFFE0F2E9)
private val VerdeIconoSimbolo = Color(0xFF3B7A57)

// Solo se permiten las siete preguntas de PreguntasSugeridasScreen.
private val PreguntasPermitidas = setOf(
    "¿Cómo prepararme para situaciones sociales?",
    "¿Cómo comunicar cómo me siento?",
    "¿Cómo anticipar cambios en mi semana?",
    "¿Cómo organizarme en semanas de pruebas?",
    "¿Qué hacer cuando me siento sobrecargado/a?",
    "¿Cómo recuperar energía tras un día intenso?",
    "¿Qué estímulos podrían estar afectándome?"
)

// Contrato de la API Orientation / RAG. No incluye identificadores personales.
@Serializable
private data class SolicitudOrientacionRag(
    val query: String,
    @SerialName("screening_summary") val resumenFicticio: String,
    @SerialName("top_k") val topK: Int
)

@Serializable
private data class FuenteOrientacionRag(
    @SerialName("chunk_id") val chunkId: String,
    @SerialName("doc_titulo") val titulo: String,
    val seccion: String,
    val score: Double
)

@Serializable
private data class RespuestaOrientacionRag(
    val query: String,
    val response: String,
    val sources: List<FuenteOrientacionRag>,
    val layer: String,
    val blocked: Boolean,
    val disclaimer: String
)

private sealed interface EstadoOrientacionRag {
    object Cargando : EstadoOrientacionRag
    data class Recibida(val datos: RespuestaOrientacionRag) : EstadoOrientacionRag
    data class Error(val mensaje: String) : EstadoOrientacionRag
    object NoDisponible : EstadoOrientacionRag
}

private suspend fun consultarOrientacionRag(pregunta: String): RespuestaOrientacionRag {
    // Segunda barrera: no se permite consultar desde una compilación release.
    check(BuildConfig.DEBUG)
    require(pregunta in PreguntasPermitidas)

    val http = ScreeningApiService.cliente.post(
        "https://habitar-backend-odfe.onrender.com/api/v1/orientation/generate"
    ) {
        contentType(ContentType.Application.Json)
        setBody(
            SolicitudOrientacionRag(
                query = pregunta,
                resumenFicticio = "Perfil ficticio de prueba: esfuerzo social alto y preferencia por lo predecible moderada.",
                topK = 3
            )
        )
    }
    check(http.status.value in 200..299)
    val datos = http.body<RespuestaOrientacionRag>()
    check(datos.query == pregunta && datos.response.isNotBlank())
    return datos
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun RespuestaOrientativaScreen(
    textoPregunta: String,
    perfil: PerfilOrientacion,
    onVolverClick: () -> Unit,
    onIrAMeditacionClick: () -> Unit,
    onVerOtrosTemasClick: () -> Unit
) {
    // Se conserva perfil para no modificar NavGraph. No se usa ni se envía al servidor.
    val pregunta = textoPregunta.trim()
    val habilitada = BuildConfig.DEBUG && pregunta in PreguntasPermitidas
    var intento by remember(pregunta) { mutableIntStateOf(0) }
    var estado by remember(pregunta, intento, habilitada) {
        mutableStateOf<EstadoOrientacionRag>(
            if (habilitada) EstadoOrientacionRag.Cargando else EstadoOrientacionRag.NoDisponible
        )
    }

    // Una petición por pregunta o reintento. Se cancela al salir de la pantalla.
    LaunchedEffect(pregunta, intento, habilitada) {
        if (!habilitada) return@LaunchedEffect
        estado = EstadoOrientacionRag.Cargando
        estado = try {
            val datos = withTimeoutOrNull(120_000L) { consultarOrientacionRag(pregunta) }
            if (datos == null) {
                EstadoOrientacionRag.Error("El servidor tardó demasiado en responder. Intenta nuevamente.")
            } else {
                EstadoOrientacionRag.Recibida(datos)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            EstadoOrientacionRag.Error("No fue posible obtener la respuesta del servidor. Revisa tu conexión e intenta nuevamente.")
        }
    }

    val respuesta = (estado as? EstadoOrientacionRag.Recibida)?.datos

    Scaffold(
        containerColor = FondoPantalla,
        bottomBar = {
            Surface(color = FondoPantalla, shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
                    OutlinedButton(
                        onClick = onVerOtrosTemasClick,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(1.5.dp, MoradoPrimario)
                    ) {
                        Text("VER OTROS TEMAS", color = MoradoPrimario, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues)
                .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            // Cabecera original.
            Surface(shape = RoundedCornerShape(24.dp), color = MoradoHeader, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onVolverClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                    Text(
                        "Explora tu perfil", color = Color.White, fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f).padding(end = 48.dp), textAlign = TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(20.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier.fillMaxWidth(0.88f).clip(RoundedCornerShape(18.dp))
                        .background(MoradoHeader).padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Text(textoPregunta, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 21.sp)
                }
            }
            Spacer(Modifier.height(18.dp))

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp)) {
                    Text("Respuesta del backend", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextoNegro)
                    Spacer(Modifier.height(8.dp))
                    if (habilitada) {
                        Box(
                            Modifier.clip(RoundedCornerShape(12.dp)).background(Color(0xFFFFF1D9))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("Modo de prueba · Datos ficticios", color = Color(0xFF795000), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Respuesta técnica sin validar. No utilizar como orientación personal.",
                            fontSize = 12.sp, color = GrisApoyo, lineHeight = 18.sp
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                    when (val actual = estado) {
                        EstadoOrientacionRag.Cargando -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(26.dp), color = MoradoPrimario, strokeWidth = 3.dp)
                                Spacer(Modifier.width(14.dp))
                                Text("Consultando el motor RAG...", fontSize = 14.sp, color = TextoSecundario)
                            }
                        }
                        is EstadoOrientacionRag.Recibida -> {
                            if (actual.datos.blocked) {
                                Text("Respuesta del filtro de seguridad", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = TextoNegro)
                                Spacer(Modifier.height(8.dp))
                            }
                            // Texto recibido tal cual; no se completan ni inventan recomendaciones.
                            Text(actual.datos.response, fontSize = 14.sp, color = TextoNegro, lineHeight = 21.sp)
                            Spacer(Modifier.height(12.dp))
                            Text("Etapa: ${actual.datos.layer}", color = GrisApoyo, fontSize = 11.sp)
                            TextButton(onClick = { intento++ }) { Text("VOLVER A CONSULTAR", color = MoradoPrimario) }
                        }
                        is EstadoOrientacionRag.Error -> {
                            Text(actual.mensaje, fontSize = 14.sp, color = TextoSecundario, lineHeight = 21.sp)
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(onClick = { intento++ }, border = BorderStroke(1.dp, MoradoPrimario)) {
                                Text("REINTENTAR", color = MoradoPrimario)
                            }
                        }
                        EstadoOrientacionRag.NoDisponible -> {
                            Text("La orientación RAG está deshabilitada fuera de las pruebas internas o para preguntas no permitidas.", fontSize = 14.sp, color = TextoSecundario, lineHeight = 21.sp)
                        }
                    }
                }
            }

            if (respuesta != null) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF3F4F8)).padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Column {
                        Text("Fragmentos recuperados por el RAG", fontSize = 12.sp, color = TextoNegro, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("No implica que respalden todas las recomendaciones.", fontSize = 11.sp, color = GrisApoyo)
                        Spacer(Modifier.height(8.dp))
                        if (respuesta.sources.isEmpty()) {
                            Text("El servidor no devolvió fragmentos.", fontSize = 12.sp, color = GrisApoyo)
                        } else {
                            respuesta.sources.forEachIndexed { index, fuente ->
                                if (index > 0) Spacer(Modifier.height(8.dp))
                                Text(fuente.titulo, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextoNegro, lineHeight = 17.sp)
                                Text("${fuente.seccion}\n${fuente.chunkId}\nSimilitud: ${fuente.score}", fontSize = 12.sp, color = GrisApoyo, lineHeight = 17.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            // Acceso independiente a la herramienta existente, no una recomendación del RAG.
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onIrAMeditacionClick() },
                shape = RoundedCornerShape(16.dp), color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE5E7EB))
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(VerdeIconoFondo),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("❀", fontSize = 20.sp, color = VerdeIconoSimbolo)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Ir a Meditación", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextoNegro)
                        Spacer(Modifier.height(2.dp))
                        Text("Explorar herramienta de HabiTAR", fontSize = 13.sp, color = GrisApoyo)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Ir a herramienta", tint = Color(0xFF707889))
                }
            }
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(VerdeDisclaimerFondo).padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.width(4.dp).height(36.dp).clip(RoundedCornerShape(2.dp)).background(VerdeDisclaimerBarra))
                Spacer(Modifier.width(12.dp))
                Text(
                    respuesta?.disclaimer?.takeIf { it.isNotBlank() }
                        ?: "Es una orientación general, no reemplaza la opinión de un profesional de la salud.",
                    fontSize = 13.sp, color = VerdeDisclaimerTexto, lineHeight = 18.sp, fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
