package com.example.habitar.features.autoconocimiento

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MoradoHeader = Color(0xFF5E72E4)
private val MoradoPrimario = Color(0xFF6C63FF)
private val FondoPantalla = Color(0xFFF8F9FE)
private val TextoNegro = Color(0xFF1C1B1F)
private val TextoSecundario = Color(0xFF49454F)
private val GrisApoyo = Color(0xFF6B7280)

@Composable
fun ApoyoInmediatoScreen(
    onVolverClick: () -> Unit,
    onIrAEmergenciaClick: () -> Unit
) {
    val context = LocalContext.current
    var mostrarServicios by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = FondoPantalla,
        bottomBar = {
            Surface(
                color = FondoPantalla,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                ) {
                    OutlinedButton(
                        onClick = onVolverClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(1.5.dp, MoradoPrimario)
                    ) {
                        Text(
                            text = "VOLVER A LO QUE ESTABA HACIENDO",
                            color = MoradoPrimario,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            letterSpacing = 0.5.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Cabecera Cápsula "Apoyo inmediato"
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
                        text = "Apoyo inmediato",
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

            // Título
            Text(
                text = "Lo que sientes es importante",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextoNegro
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Subtítulo
            Text(
                text = "Si estás pasando por un momento muy difícil, mereces apoyo ahora. No tienes que resolverlo solo/a.",
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = TextoSecundario,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Las dos acciones comparten el mismo borde y la misma flecha.
            TarjetaApoyoInmediato(
                icono = "☎",
                iconoFondo = MoradoHeader,
                iconoColor = Color.White,
                titulo = "Ir a Emergencia",
                subtitulo = "Tus contactos y pasos para calmarte",
                onClick = onIrAEmergenciaClick
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Consejo informativo: no abre ninguna pantalla.
            TarjetaApoyoInmediato(
                icono = "♡",
                iconoFondo = Color(0xFFDCEDE5),
                iconoColor = Color(0xFF3B7A57),
                titulo = "Hablar con alguien de confianza",
                subtitulo = "Una persona cercana puede acompañarte",
                onClick = null
            )

            Spacer(modifier = Modifier.height(14.dp))

            TarjetaApoyoInmediato(
                icono = "✚",
                iconoFondo = Color(0xFFEDF0FA),
                iconoColor = MoradoHeader,
                titulo = "Servicios de salud o emergencia",
                subtitulo = "Consulta los números de asistencia disponibles",
                onClick = { mostrarServicios = true }
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (mostrarServicios) {
        AlertDialog(
            onDismissRequest = { mostrarServicios = false },
            containerColor = Color(0xFFF0EDF5),
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = "Servicios de apoyo",
                    fontWeight = FontWeight.Bold,
                    color = TextoNegro
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Selecciona el servicio que necesitas.",
                        color = TextoSecundario,
                        fontSize = 14.sp
                    )
                    OpcionServicioApoyo(
                        titulo = "SAMU",
                        numero = "131",
                        descripcion = "Emergencias médicas o peligro vital.",
                        colorNumero = Color(0xFFC62828),
                        onClick = { abrirMarcadorApoyo(context, "131") }
                    )
                    OpcionServicioApoyo(
                        titulo = "Prevención del suicidio",
                        numero = "*4141",
                        descripcion = "Apoyo gratuito y confidencial ante crisis asociadas al suicidio. Desde celulares, las 24 horas.",
                        colorNumero = MoradoHeader,
                        onClick = { abrirMarcadorApoyo(context, "*4141") }
                    )
                    OpcionServicioApoyo(
                        titulo = "Salud Responde",
                        numero = "600 360 7777",
                        descripcion = "Información y orientación en salud, las 24 horas.",
                        colorNumero = MoradoHeader,
                        onClick = { abrirMarcadorApoyo(context, "6003607777") }
                    )
                    Text(
                        text = "Se abrirá el marcador de tu teléfono. Tú decides si realizas la llamada.",
                        color = GrisApoyo,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarServicios = false }) {
                    Text(
                        text = "CERRAR",
                        color = MoradoPrimario,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}

// Tarjeta interactiva o consejo, según tenga una acción asociada.
@Composable
private fun TarjetaApoyoInmediato(
    icono: String,
    iconoFondo: Color,
    iconoColor: Color,
    titulo: String,
    subtitulo: String,
    onClick: (() -> Unit)?
) {
    val interactiva = onClick != null
    val contenido: @Composable () -> Unit = {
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
                    fontSize = 22.sp,
                    color = iconoColor
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (interactiva) TextoNegro else Color(0xFF2E5A44)
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitulo,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = if (interactiva) GrisApoyo else Color(0xFF426B58)
                )
            }

            if (interactiva) {
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MoradoPrimario
                )
            }
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, MoradoPrimario),
            content = contenido
        )
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFEDF6F2),
            content = contenido
        )
    }
}

@Composable
private fun OpcionServicioApoyo(
    titulo: String,
    numero: String,
    descripcion: String,
    colorNumero: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    color = TextoNegro,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = numero,
                    color = colorNumero,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = descripcion,
                    color = TextoSecundario,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = Icons.Filled.Call,
                contentDescription = null,
                tint = colorNumero
            )
        }
    }
}

// ACTION_DIAL abre el marcador sin llamar ni solicitar permiso CALL_PHONE.
// Uri.fromParts conserva el número especial *4141 como parte del esquema tel.
private fun abrirMarcadorApoyo(context: Context, numero: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", numero, null))
        context.startActivity(intent)
    } catch (_: android.content.ActivityNotFoundException) {
        Toast.makeText(
            context,
            "No hay marcador disponible. Número de asistencia: $numero",
            Toast.LENGTH_LONG
        ).show()
    } catch (_: SecurityException) {
        Toast.makeText(
            context,
            "No se pudo abrir el marcador. Número: $numero",
            Toast.LENGTH_LONG
        ).show()
    }
}
