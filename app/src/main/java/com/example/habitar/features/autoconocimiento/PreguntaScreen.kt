package com.example.habitar.features.autoconocimiento

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MoradoPrimario = Color(0xFF584BD6)
private val MoradoHeader = Color(0xFF4E5FC6)
private val FondoPantalla = Color(0xFFF8F9FE)
private val TextoNegro = Color(0xFF1C1B1F)
private val GrisBorde = Color(0xFFE0E0E0)
private val MoradoSeleccionFondo = Color(0xFFF0EEFF)
private val GrisDotInactivo = Color(0xFF828897)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreguntaScreen(
    idSeccion: Int,
    viewModel: AutoconocimientoViewModel,
    indiceInicial: Int = 0,
    esModoEdicion: Boolean = false,
    onVolverClick: () -> Unit,
    onPausarClick: () -> Unit,
    onFinishSeccion: () -> Unit
) {
    val preguntas = if (idSeccion == 1) viewModel.preguntasCatq else viewModel.preguntasRbq2a
    val totalPreguntas = preguntas.size

    var indiceActual by rememberSaveable(idSeccion, indiceInicial, esModoEdicion) {
        mutableIntStateOf(indiceInicial.coerceIn(0, (totalPreguntas - 1).coerceAtLeast(0)))
    }
    val idPreguntaActual = indiceActual + 1

    val respuestaGuardada = viewModel.obtenerRespuestaActual(idSeccion, idPreguntaActual)
    var respuestaTemporal by rememberSaveable(idSeccion, indiceInicial, esModoEdicion) {
        mutableStateOf(respuestaGuardada)
    }
    val opcionSeleccionada = if (esModoEdicion) respuestaTemporal else respuestaGuardada

    val textoPregunta = preguntas.getOrElse(indiceActual) { "" }
    val tituloSeccion = if (idSeccion == 1) "Cómo me relaciono" else "Rutinas e intereses"

    val opciones = if (idSeccion == 1) {
        listOf(
            1 to "Totalmente en desacuerdo",
            2 to "En desacuerdo",
            3 to "Algo en desacuerdo",
            4 to "Neutro",
            5 to "Algo de acuerdo",
            6 to "De acuerdo",
            7 to "Totalmente de acuerdo"
        )
    } else {
        listOf(
            1 to "Nunca o casi nunca",
            2 to "A veces",
            3 to "Con frecuencia"
        )
    }

    val rangoValido = if (idSeccion == 1) 1..7 else 1..3
    val pendientes = preguntas.indices.filter { index ->
        viewModel.obtenerRespuestaActual(idSeccion, index + 1)?.let { it in rangoValido } != true
    }
    val respondidas = totalPreguntas - pendientes.size
    val respuestaValida = opcionSeleccionada?.let { it in rangoValido } == true
    val alturaOpcion = if (idSeccion == 2) 56.dp else 48.dp
    val estadoBolitas = rememberLazyListState()
    val scrollContenido = rememberScrollState()

    LaunchedEffect(indiceActual, esModoEdicion) {
        if (!esModoEdicion && totalPreguntas > 0) {
            estadoBolitas.scrollToItem((indiceActual - 2).coerceAtLeast(0))
        }
        scrollContenido.scrollTo(0)
    }

    Scaffold(
        containerColor = FondoPantalla
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Cabecera Cápsula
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
                    IconButton(onClick = {
                        if (esModoEdicion) {
                            onVolverClick()
                        } else if (indiceActual > 0) {
                            indiceActual--
                        } else {
                            onVolverClick()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Retroceder",
                            tint = Color.White
                        )
                    }

                    Text(
                        text = tituloSeccion,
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

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Pregunta ${indiceActual + 1} de $totalPreguntas · $respondidas respondidas",
                fontSize = 13.sp,
                color = Color(0xFF49454F),
                textAlign = TextAlign.Center
            )

            // Los puntos conservan su tamaño visual y tienen un área táctil mayor.
            if (!esModoEdicion) {
                LazyRow(
                    state = estadoBolitas,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(preguntas) { index, _ ->
                        val yaRespondida = index !in pendientes
                        val esActual = index == indiceActual
                        val colorPunto = when {
                            esActual -> MoradoPrimario
                            yaRespondida -> MoradoHeader
                            else -> GrisDotInactivo
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    contentDescription = "Pregunta ${index + 1}, ${if (yaRespondida) "respondida" else "pendiente"}"
                                }
                                .selectable(
                                    selected = esActual,
                                    onClick = { indiceActual = index },
                                    role = Role.Tab
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (esActual) 9.dp else 7.dp)
                                    .clip(CircleShape)
                                    .background(colorPunto)
                            )
                        }
                    }
                }
            }

            // El contenido se desplaza sin ocultar los botones inferiores.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollContenido)
                    .padding(bottom = 12.dp)
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Enunciado de la Pregunta con Botón (?)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = "${indiceActual + 1}. $textoPregunta",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextoNegro,
                        lineHeight = 24.sp,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = "Ayuda sobre esta pregunta" }
                            .clickable(role = Role.Button) { viewModel.setAyudaVisible(true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).background(MoradoPrimario),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "?",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Lista de Opciones
                Column(
                    modifier = Modifier.fillMaxWidth().selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    opciones.forEach { (valor, texto) ->
                        val seleccionada = opcionSeleccionada == valor

                        val colorFondo = if (seleccionada) MoradoSeleccionFondo else Color.White
                        val colorBorde = if (seleccionada) MoradoPrimario else Color(0xFF828897)
                        val grosorBorde = if (seleccionada) 2.dp else 1.dp
                        val pesoTexto = if (seleccionada) FontWeight.Bold else FontWeight.Normal

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = alturaOpcion)
                                .selectable(
                                    selected = seleccionada,
                                    role = Role.RadioButton,
                                    onClick = {
                                        if (esModoEdicion) {
                                            respuestaTemporal = valor
                                        } else {
                                            viewModel.guardarRespuesta(idSeccion, idPreguntaActual, valor)
                                        }
                                    }
                                ),
                            shape = RoundedCornerShape(12.dp),
                            color = colorFondo,
                            border = BorderStroke(grosorBorde, colorBorde)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = alturaOpcion)
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = texto,
                                    fontSize = 15.sp,
                                    fontWeight = pesoTexto,
                                    color = if (seleccionada) MoradoPrimario else TextoNegro
                                )
                            }
                        }
                    }
                }

            }

            // Botones Inferiores Inteligentes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (esModoEdicion) onVolverClick() else onPausarClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.5.dp, MoradoPrimario)
                ) {
                    Text(
                        text = if (esModoEdicion) "CANCELAR" else "PAUSAR",
                        color = MoradoPrimario,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                val esUltimaPregunta = indiceActual == totalPreguntas - 1

                val textoBoton = when {
                    esModoEdicion -> "GUARDAR Y REVISAR"
                    pendientes.isEmpty() -> "REVISAR"
                    esUltimaPregunta -> "IR A PENDIENTE"
                    else -> "SIGUIENTE"
                }

                Button(
                    onClick = {
                        if (esModoEdicion) {
                            val valor = respuestaTemporal
                            if (valor != null && valor in rangoValido) {
                                viewModel.guardarRespuesta(idSeccion, idPreguntaActual, valor)
                                onFinishSeccion()
                            }
                        } else {
                            // Comprobar el estado real al pulsar, no solo el texto del botón.
                            val primeraPendiente = preguntas.indices.firstOrNull { index ->
                                viewModel.obtenerRespuestaActual(idSeccion, index + 1)
                                    ?.let { it in rangoValido } != true
                            }
                            when {
                                primeraPendiente == null && totalPreguntas > 0 -> onFinishSeccion()
                                esUltimaPregunta && primeraPendiente != null -> indiceActual = primeraPendiente
                                indiceActual < totalPreguntas - 1 -> indiceActual++
                            }
                        }
                    },
                    enabled = respuestaValida && totalPreguntas > 0,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoradoPrimario,
                        disabledContainerColor = GrisBorde
                    )
                ) {
                    Text(
                        text = textoBoton,
                        color = if (respuestaValida && totalPreguntas > 0) Color.White else Color(0xFF49454F),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // BottomSheet S07: Ayuda Contextual Única por Pregunta
        if (viewModel.mostrarAyudaBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = { viewModel.setAyudaVisible(false) },
                containerColor = Color.White,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 36.dp)
                ) {
                    Text(
                        text = "¿A qué se refiere esta pregunta?",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextoNegro
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val textoExplicacion = obtenerExplicacionPregunta(idSeccion, idPreguntaActual)

                    Text(
                        text = textoExplicacion,
                        fontSize = 15.sp,
                        color = Color(0xFF49454F),
                        lineHeight = 22.sp
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = { viewModel.setAyudaVisible(false) },
                        colors = ButtonDefaults.buttonColors(containerColor = MoradoPrimario),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "Entendido",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Mapeo clínico contextual de cada pregunta del screening
 * con ejemplos de la vida universitaria cotidiana.
 */
private fun obtenerExplicacionPregunta(idSeccion: Int, numeroPregunta: Int): String {
    if (idSeccion == 1) {
        // CAT-Q (Preguntas 1 a 25)
        return when (numeroPregunta) {
            1 -> "Pensar deliberadamente en tu cuerpo y rostro: Por ejemplo, calcular dónde poner las manos o qué cara poner al saludar a un profesor o compañero."
            2 -> "Monitorear para parecer natural: Vigilar constantemente tus gestos o postura para que los demás no noten que estás haciendo un esfuerzo por encajar."
            3 -> "Sentir necesidad de fingir: Se refiere a si puedes mostrarte tal como eres sin actuar ni inventar una personalidad distinta para caer bien."
            4 -> "Pensar qué expresión facial poner: Tener que decidir conscientemente si sonreír, asentir o mostrar sorpresa en medio de una conversación."
            5 -> "Ajustar lenguaje corporal o tono de voz: Cambiar tu forma de hablar, volumen o postura para agradar o hacer sentir cómoda a la otra persona."
            6 -> "Practicar expresiones o postura: Ensayar frente al espejo o mentalmente cómo verte más seguro, relajado o accesible antes de entrar a clases o a una reunión."
            7 -> "Saber cuándo es tu turno de hablar: Percibir de forma natural las pausas de una conversación grupal sin interrumpir ni quedarte callado por duda."
            8 -> "Obligarte a hacer contacto visual: Mirar a los ojos porque sabes que se espera socialmente, aunque te resulte incómodo, cansador o te desconcentre."
            9 -> "Controlar emociones para no incomodar: Reprimir o esconder que estás nervioso, frustrado o muy emocionado para no generar tensión en el grupo."
            10 -> "Sentir que interpretas un papel: Sentir que te pones una 'máscara' o actúas un personaje distinto según el grupo con el que estés."
            11 -> "Recordarte sonreír: Tener que darte una orden mental ('tengo que sonreír ahora') cuando alguien te cuenta una buena noticia."
            12 -> "Mantener una conversación fluida: Se refiere a si charlar de forma espontánea te sale fácil y sin esfuerzo, o si te cuesta sostener el ritmo."
            13 -> "Copiar comportamiento o frases: Imitar los gestos, muletillas o forma de reaccionar de tus compañeros para pasar desapercibido o encajar."
            14 -> "Evitar hablar demasiado de tus intereses: Frenarte conscientemente para no extenderte mucho sobre un tema que te apasiona, por miedo a aburrir."
            15 -> "Pensar temas de antemano: Preparar mentalmente de qué hablar (series, pruebas, clima) antes de juntarte con gente o ir a un evento."
            16 -> "Analizar situaciones después: Repasar en tu cabeza lo que dijiste o hiciste tras una conversación, preguntándote si sonó raro o estuvo bien."
            17 -> "Ocultar rarezas o peculiaridades: Esconder manías, movimientos o gustos personales para que no te juzguen o te miren extraño."
            18 -> "Usar frases ensayadas o guiones: Tener respuestas o saludos prearmados en tu mente para situaciones repetidas (ej. pedir algo o responder un '¿cómo estás?')."
            19 -> "Sentirse relajado y espontáneo: Poder estar en una reunión social sin estar calculando cada palabra o movimiento."
            20 -> "Mirar cómo actúan los demás: Observar las reacciones de la gente alrededor para saber si deberías reírte, quedarte serio o responder igual."
            21 -> "Finjo interés para mantener la armonía: Asentir y mostrarte interesado en un tema que no te llama la atención solo para evitar incomodar a la otra persona."
            22 -> "Relacionarse con personas nuevas: Se refiere a qué tan fácil o difícil te resulta conocer gente nueva e iniciar conversaciones desde cero."
            23 -> "Agotamiento tras socializar: Terminar física y mentalmente drenado después de estar en grupo, necesitando silencio o tiempo a solas para recargar."
            24 -> "Ser completamente tú mismo: Sentir que con otras personas puedes expresarte con libertad sin tener que filtrar tu forma de ser."
            25 -> "Ocultar malestar en lugares ruidosos: Disimular que te molestan las luces, el ruido del casino o la multitud para no parecer exagerado."
            else -> "Describe el esfuerzo consciente por adaptar tu conducta y lenguaje en contextos sociales cotidianos."
        }
    } else {
        // RBQ-2A (Preguntas 1 a 20)
        return when (numeroPregunta) {
            1 -> "Cambiar de actividad sin aviso: Costarte dejar lo que estás haciendo (estudiar, jugar, leer) para pasar a otra tarea si no te avisaron antes."
            2 -> "Ordenar o alinear objetos: Acomodar lápices, cuadernos, libros o cosas de tu escritorio siguiendo un patrón, simetría o regla estricta."
            3 -> "Movimientos repetitivos: Aletear, mecerte, mover los pies o tronarte los dedos cuando estás muy concentrado, ansioso o emocionado."
            4 -> "Preferir siempre la misma comida: Elegir exactamente los mismos platos o menú todos los días, evitando probar comidas o texturas nuevas."
            5 -> "Temas que te apasionan por horas: Intereses profundos en los que puedes investigar o hablar durante horas sin notar el paso del tiempo."
            6 -> "Cambios imprevistos de horario: Sentir angustia, irritación o bloqueo si suspenden una clase o cambian la hora de una reunión a última hora."
            7 -> "Seguir exactamente la misma ruta: Usar siempre el mismo camino, paradero o recorrido para ir a la universidad o lugares habituales."
            8 -> "Explorar texturas de forma repetitiva: Tocar telas suaves, oler objetos o pasar los dedos por superficies específicas porque te genera calma."
            9 -> "Rituales o pasos obligatorios: Seguir una secuencia fija de acciones antes de estudiar, trabajar o acostarte (si falta un paso, sientes incomodidad)."
            10 -> "Tolerar que muevan tus cosas: Molestarte mucho si alguien cambia de lugar tus pertenencias o altera el orden de tu espacio personal."
            11 -> "Preguntar lo mismo una y otra vez: Repetir preguntas sobre un tema que te preocupa o interesa para confirmar seguridad, aunque ya sepas la respuesta."
            12 -> "Molestia por ruidos o luces específicas: Incomodidad intensa frente a sonidos cotidianos (masticar, murmullos, zumbidos) o luces que parpadean."
            13 -> "Enfocar conversaciones en tus intereses: Preferir llevar la charla hacia los temas que dominas o te apasionan antes que hablar de temas generales."
            14 -> "Revisar cosas repetidamente: Chequear varias veces si cerraste la puerta, la mochila o si pusiste la alarma, más de lo necesario."
            15 -> "Dificultad para detener una actividad: No poder parar un trabajo, dibujo o tarea hasta sentir que quedó exactamente 'perfecta'."
            16 -> "Coleccionar o acumular objetos específicos: Guardar objetos por su forma, historia o valor personal aunque otros los consideren poco útiles."
            17 -> "Irritación si interrumpen tu rutina: Sentirte incómodo o frustrado cuando alguien o algo corta el plan que tenías estructurado para tu día."
            18 -> "Notar detalles minuciosos: Darte cuenta de pequeños errores, sonidos, patrones o cambios en el entorno que la mayoría pasa por alto."
            19 -> "Preferir actividades predecibles: Sentirte más tranquilo con planes estructurados donde sabes hora, lugar y qué va a pasar, frente a lo improvisado."
            20 -> "Repetir frases, citas o sonidos: Repetir en voz baja o en tu mente diálogos de series, palabras o melodías de forma frecuente."
            else -> "Se refiere a patrones de rutina, preferencias sensoriales o intereses profundos en tu vida diaria."
        }
    }
}