package com.example.habitar.features.autoconocimiento

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MoradoPrimario = Color(0xFF6C63FF)
private val MoradoHeader = Color(0xFF5E72E4)
private val MoradoTexto = Color(0xFF5346C4)
private val FondoPantalla = Color(0xFFF8F9FE)
private val TextoNegro = Color(0xFF1C1B1F)
private val TextoSecundario = Color(0xFF49454F)
private val FondoProgreso = Color(0xFFEBEDFC)
private val FondoRespuesta = Color(0xFFEFEDFF)
private val BordeTarjeta = Color(0xFFE1E2EB)
private val FondoPendiente = Color(0xFFFFF3DB)
private val TextoPendiente = Color(0xFF805615)

@Composable
fun RevisionSeccionScreen(
    idSeccion: Int,
    preguntas: List<String>,
    respuestas: Map<Int, Int>,
    onVolverClick: () -> Unit,
    onEditarPreguntaClick: (indicePregunta: Int) -> Unit,
    onConfirmarClick: () -> Unit
) {
    val nombreSeccion = when (idSeccion) {
        1 -> "Cómo me relaciono"
        2 -> "Rutinas e intereses"
        3 -> "Sensibilidad sensorial"
        else -> "Comunicación"
    }
    val rangoValido = when (idSeccion) {
        1 -> 1..7
        2 -> 1..3
        else -> IntRange.EMPTY
    }
    val totalEsperado = when (idSeccion) {
        1 -> 25
        2 -> 20
        else -> 0
    }
    val totalPreguntas = preguntas.size
    val respondidas = preguntas.indices.count { index ->
        respuestas[index + 1]?.let { it in rangoValido } == true
    }
    val pendientes = totalPreguntas - respondidas
    val seccionCompleta = totalEsperado > 0 &&
            totalPreguntas == totalEsperado && respondidas == totalPreguntas
    val progreso = if (totalPreguntas > 0) {
        respondidas.toFloat() / totalPreguntas.toFloat()
    } else 0f
    val porcentaje = (progreso * 100).toInt()

    Scaffold(
        containerColor = FondoPantalla,
        bottomBar = {
            Surface(
                color = FondoPantalla,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (!seccionCompleta) {
                        Text(
                            text = if (pendientes > 0) {
                                "Completa las preguntas pendientes para continuar."
                            } else {
                                "No se puede confirmar esta sección."
                            },
                            fontSize = 13.sp,
                            color = TextoSecundario,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Button(
                        onClick = { if (seccionCompleta) onConfirmarClick() },
                        enabled = seccionCompleta,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MoradoTexto,
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFE1E1E9),
                            disabledContentColor = Color(0xFF64646F)
                        ),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                    ) {
                        Text(
                            text = "CONFIRMAR SECCIÓN",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().padding(paddingValues)
        ) {
            Spacer(Modifier.height(16.dp))
            // Cabecera original de HabiTAR.
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MoradoHeader,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth()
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
                        text = "Revisa tus respuestas",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.width(48.dp))
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = nombreSeccion,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextoNegro
                        )
                        Surface(
                            color = FondoProgreso,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "$respondidas de $totalPreguntas respondidas",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MoradoTexto,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "$porcentaje%",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MoradoTexto
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progreso },
                                    modifier = Modifier.fillMaxWidth().height(7.dp),
                                    color = MoradoPrimario,
                                    trackColor = Color(0xFFD6D8EF)
                                )
                                Text(
                                    text = when {
                                        seccionCompleta -> "Todas las preguntas están respondidas."
                                        pendientes == 1 -> "Te queda 1 pregunta por responder."
                                        pendientes > 1 -> "Te quedan $pendientes preguntas por responder."
                                        else -> "Sección no disponible."
                                    },
                                    fontSize = 13.sp,
                                    color = MoradoTexto,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                        Text(
                            text = "Revisa tus respuestas y edita las que quieras antes de confirmar.",
                            fontSize = 14.sp,
                            color = TextoSecundario,
                            lineHeight = 21.sp
                        )
                    }
                }
                itemsIndexed(preguntas, key = { index, _ -> index + 1 }) { index, textoPregunta ->
                    val idPregunta = index + 1
                    val valor = respuestas[idPregunta]
                    val respuestaValida = valor?.let { it in rangoValido } == true
                    val textoRespuesta = if (respuestaValida) {
                        obtenerTextoRespuesta(idSeccion, valor ?: 0)
                    } else "Sin responder"
                    val accion = if (respuestaValida) "Editar" else "Responder"

                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BordeTarjeta),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Pregunta $idPregunta de $totalPreguntas",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextoSecundario
                            )
                            Text(
                                text = textoPregunta,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextoNegro,
                                lineHeight = 22.sp
                            )
                            HorizontalDivider(color = BordeTarjeta)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Tu respuesta",
                                        fontSize = 12.sp,
                                        color = TextoSecundario
                                    )
                                    Surface(
                                        color = if (respuestaValida) FondoRespuesta else FondoPendiente,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = textoRespuesta,
                                            fontSize = 14.sp,
                                            lineHeight = 20.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (respuestaValida) MoradoTexto else TextoPendiente,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                                // La navegación recibe el índice desde cero.
                                TextButton(
                                    onClick = { onEditarPreguntaClick(index) },
                                    colors = ButtonDefaults.textButtonColors(contentColor = MoradoTexto),
                                    modifier = Modifier.heightIn(min = 48.dp).semantics {
                                        contentDescription = "$accion pregunta $idPregunta"
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(accion, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        text = if (seccionCompleta) {
                            "Puedes confirmar cuando tengas todo listo."
                        } else {
                            "Puedes volver a las preguntas pendientes cuando quieras."
                        },
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = TextoSecundario,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    )
                }
            }
        }
    }
}

private fun obtenerTextoRespuesta(idSeccion: Int, valor: Int): String = when (idSeccion) {
    1 -> when (valor) {
        1 -> "Totalmente en desacuerdo"
        2 -> "En desacuerdo"
        3 -> "Algo en desacuerdo"
        4 -> "Neutro"
        5 -> "Algo de acuerdo"
        6 -> "De acuerdo"
        7 -> "Totalmente de acuerdo"
        else -> "Sin responder"
    }
    2 -> when (valor) {
        1 -> "Nunca o casi nunca"
        2 -> "A veces"
        3 -> "Con frecuencia"
        else -> "Sin responder"
    }
    else -> "Sin responder"
}
