package com.example.habitar.features.autoconocimiento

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class EstadoSeccion {
    COMPLETA, EN_CURSO, POR_EMPEZAR, PROXIMAMENTE
}

data class ItemSeccion(
    val id: Int,
    val titulo: String,
    val subtitulo: String,
    val iconoSimbolo: String,
    val iconoFondo: Color,
    val iconoColor: Color,
    val estado: EstadoSeccion,
    val textoEstado: String,
    val habilitada: Boolean = true
)

private val MoradoHeader = Color(0xFF4E5FC6)
private val MoradoPrimario = Color(0xFF584BD6)
private val FondoPantalla = Color(0xFFF8F9FE)
private val TextoNegro = Color(0xFF1C1B1F)
private val TextoSecundario = Color(0xFF49454F)
private val GrisApoyo = Color(0xFF5F6674)

@Composable
fun HubSeccionesScreen(
    viewModel: AutoconocimientoViewModel,
    onNavigateBack: () -> Unit,
    onSelectSeccion: (Int) -> Unit,
    onNavigateToApoyoInmediato: () -> Unit,
    onVerOrientacion: () -> Unit
) {
    val context = LocalContext.current
    var mostrarDialogoReiniciar by remember { mutableStateOf(false) }

    // Una respuesta cuenta solo si pertenece a una pregunta y rango válidos.
    val totalCatq = viewModel.obtenerTotalPreguntas(1)
    val totalRbq = viewModel.obtenerTotalPreguntas(2)
    val respondidasCatq = (1..totalCatq).count { id ->
        viewModel.obtenerRespuestaActual(1, id)?.let { it in 1..7 } == true
    }
    val respondidasRbq = (1..totalRbq).count { id ->
        viewModel.obtenerRespuestaActual(2, id)?.let { it in 1..3 } == true
    }

    // La sección requiere todas sus respuestas y la confirmación de revisión.
    val catqCompleta = totalCatq > 0 && respondidasCatq == totalCatq &&
            viewModel.estaSeccionCompletada(1)
    val rbqCompleta = totalRbq > 0 && respondidasRbq == totalRbq &&
            viewModel.estaSeccionCompletada(2)

    val estado1 = when {
        catqCompleta -> EstadoSeccion.COMPLETA
        respondidasCatq > 0 -> EstadoSeccion.EN_CURSO
        else -> EstadoSeccion.POR_EMPEZAR
    }
    val textoEstado1 = when (estado1) {
        EstadoSeccion.COMPLETA -> "Completa"
        EstadoSeccion.EN_CURSO -> "En curso · $respondidasCatq/$totalCatq"
        EstadoSeccion.POR_EMPEZAR -> "Por empezar"
        EstadoSeccion.PROXIMAMENTE -> "Próximamente"
    }

    val estado2 = when {
        rbqCompleta -> EstadoSeccion.COMPLETA
        respondidasRbq > 0 -> EstadoSeccion.EN_CURSO
        else -> EstadoSeccion.POR_EMPEZAR
    }
    val textoEstado2 = when (estado2) {
        EstadoSeccion.COMPLETA -> "Completa"
        EstadoSeccion.EN_CURSO -> "En curso · $respondidasRbq/$totalRbq"
        EstadoSeccion.POR_EMPEZAR -> "Por empezar"
        EstadoSeccion.PROXIMAMENTE -> "Próximamente"
    }

    val ambasCompletas = catqCompleta && rbqCompleta
    val seccionesCompletas = listOf(catqCompleta, rbqCompleta).count { it }

    val secciones = listOf(
        ItemSeccion(
            id = 1,
            titulo = "Cómo me relaciono",
            subtitulo = "Comunicación y situaciones sociales",
            iconoSimbolo = "👥",
            iconoFondo = Color(0xFFE8F0FE),
            iconoColor = MoradoHeader,
            estado = estado1,
            textoEstado = textoEstado1,
            habilitada = true
        ),
        ItemSeccion(
            id = 2,
            titulo = "Rutinas e intereses",
            subtitulo = "Hábitos, cambios y temas favoritos",
            iconoSimbolo = "📋",
            iconoFondo = Color(0xFFF3E8FF),
            iconoColor = Color(0xFF9333EA),
            estado = estado2,
            textoEstado = textoEstado2,
            habilitada = true
        ),
        ItemSeccion(
            id = 3,
            titulo = "Cómo percibo las cosas",
            subtitulo = "Detalles, patrones y atención",
            iconoSimbolo = "🔍",
            iconoFondo = Color(0xFFE0F2FE),
            iconoColor = Color(0xFF0284C7),
            estado = EstadoSeccion.PROXIMAMENTE,
            textoEstado = "Próximamente",
            habilitada = false
        ),
        ItemSeccion(
            id = 4,
            titulo = "Mi experiencia cotidiana",
            subtitulo = "Sensaciones y vivencias personales",
            iconoSimbolo = "🏠",
            iconoFondo = Color(0xFFFEF3C7),
            iconoColor = Color(0xFFD97706),
            estado = EstadoSeccion.PROXIMAMENTE,
            textoEstado = "Próximamente",
            habilitada = false
        )
    )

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

            // Cabecera Cápsula "Tu recorrido"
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
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                    Text(
                        text = "Tu recorrido",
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

            Spacer(modifier = Modifier.height(20.dp))

            // Subtítulo
            Text(
                text = "Completa las dos secciones disponibles para ver tu orientación. Puedes hacerlas en el orden que quieras y pausar cuando lo necesites.",
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = TextoSecundario,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Progreso de las dos secciones disponibles (0, 50 o 100 %).
            Text(
                text = "$seccionesCompletas de 2 secciones completadas",
                color = TextoSecundario,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.weight(1f).height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (catqCompleta) MoradoPrimario else Color(0xFFE2E4F0))
                )
                Box(
                    modifier = Modifier.weight(1f).height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (rbqCompleta) MoradoPrimario else Color(0xFFE2E4F0))
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Las 4 Tarjetas de sección
            secciones.forEach { seccion ->
                TarjetaHubSeccion(
                    seccion = seccion,
                    onClick = {
                        if (seccion.habilitada) onSelectSeccion(seccion.id)
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Botón Dinámico Inteligente
            val textoBoton = when {
                ambasCompletas -> "VER TU ORIENTACIÓN"
                !catqCompleta -> if (respondidasCatq > 0) "CONTINUAR SECCIÓN" else "COMENZAR SECCIÓN"
                else -> if (respondidasRbq > 0) "CONTINUAR SECCIÓN" else "COMENZAR SECCIÓN"
            }

            Button(
                onClick = {
                    when {
                        ambasCompletas -> onVerOrientacion()
                        !catqCompleta -> onSelectSeccion(1)
                        else -> onSelectSeccion(2)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MoradoPrimario),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(
                    text = textoBoton,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Enlace de Apoyo Inmediato (Lleva a S17)
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "¿Necesitas apoyo ahora?",
                    color = MoradoPrimario,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onNavigateToApoyoInmediato() }
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            // Enlace para reiniciar el progreso local
            if (respondidasCatq > 0 || respondidasRbq > 0 || catqCompleta || rbqCompleta) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Reiniciar cuestionario y borrar respuestas locales",
                        color = Color(0xFFB3261E),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { mostrarDialogoReiniciar = true }
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        // Diálogo de Confirmación para borrar
        if (mostrarDialogoReiniciar) {
            AlertDialog(
                onDismissRequest = { mostrarDialogoReiniciar = false },
                title = { Text(text = "¿Reiniciar cuestionario?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        text = "Se borrarán las respuestas y el progreso guardados en este dispositivo para que puedas comenzar de cero. Esta acción no elimina resultados que se hayan guardado en el servidor ni archivos PDF descargados.",
                        fontSize = 14.sp,
                        color = TextoSecundario
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.reiniciarProgreso()
                            mostrarDialogoReiniciar = false
                            Toast.makeText(context, "Progreso local borrado. Puedes comenzar de nuevo.", Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E))
                    ) {
                        Text(text = "Sí, borrar", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { mostrarDialogoReiniciar = false }) {
                        Text(text = "Cancelar", color = GrisApoyo)
                    }
                }
            )
        }
    }
}

@Composable
private fun TarjetaHubSeccion(
    seccion: ItemSeccion,
    onClick: () -> Unit
) {
    val (badgeFondo, badgeTextoColor) = when (seccion.estado) {
        EstadoSeccion.COMPLETA -> Color(0xFFE0F2E9) to Color(0xFF2E5A44)
        EstadoSeccion.EN_CURSO -> Color(0xFFE6E9FC) to MoradoPrimario
        EstadoSeccion.POR_EMPEZAR -> Color(0xFFF0F1F5) to Color(0xFF596470)
        EstadoSeccion.PROXIMAMENTE -> Color(0xFFE5E7EB) to Color(0xFF596470)
    }

    val fondoTarjeta = if (seccion.habilitada) Color.White else Color(0xFFF0F1F5)
    val colorTitulo = if (seccion.habilitada) TextoNegro else Color(0xFF595F69)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = seccion.habilitada, onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = fondoTarjeta,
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
                    .background(if (seccion.habilitada) seccion.iconoFondo else Color(0xFFE3E5EB)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = seccion.iconoSimbolo,
                    fontSize = 20.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = seccion.titulo,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colorTitulo
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = seccion.subtitulo,
                    fontSize = 13.sp,
                    color = Color(0xFF596470)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeFondo)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = seccion.textoEstado,
                    color = badgeTextoColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}