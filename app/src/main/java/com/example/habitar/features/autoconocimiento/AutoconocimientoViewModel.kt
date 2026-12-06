package com.example.habitar.features.autoconocimiento

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.habitar.core.SupabaseConfig
import com.example.habitar.data.RespuestasCatq
import com.example.habitar.data.RespuestasRbq2a
import com.example.habitar.data.ScreeningApiService
import com.example.habitar.data.ScreeningRequest
import com.example.habitar.data.ScreeningResponse
import com.example.habitar.data.ScreeningResultadoSupabase
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

// Modelos del perfil dinámico de resultados
data class SubescalaResultado(
    val titulo: String,
    val nivelTexto: String, // "Baja", "Moderada", "Alta"
    val nivelColorHex: Long, // 0xFF798E9C, 0xFFD99B43, 0xFF5E5A80
    val progreso: Float,    // 0.15f a 0.95f
    val descripcion: String
)

data class PerfilOrientacion(
    val esfuerzoSocial: SubescalaResultado,
    val cuidarMuestras: SubescalaResultado,
    val preferenciaPredecible: SubescalaResultado,
    val movimientosRepetidos: SubescalaResultado
)

class AutoconocimientoViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs: SharedPreferences = application.getSharedPreferences(
        "habitar_screening_prefs",
        Context.MODE_PRIVATE
    )

    val respuestasCatq = mutableStateMapOf<Int, Int>()
    val respuestasRbq2a = mutableStateMapOf<Int, Int>()

    var mostrarAyudaBottomSheet by mutableStateOf(false)
        private set

    var perfilResultado by mutableStateOf<PerfilOrientacion?>(null)
        private set

    var origenResultado by mutableStateOf<OrigenPuntajes?>(null)
        private set

    private val mutexProcesamiento = Mutex()
    private var sincronizacion: Job? = null
    private val claveResultado = "puntajes_versionados"

    val preguntasCatq = listOf(
        "Cuando estoy interactuando con alguien, pienso deliberadamente en mi lenguaje corporal o mis expresiones faciales.",
        "Monitoreo mi lenguaje corporal o mis expresiones faciales para que parezcan naturales.",
        "Rara vez siento la necesidad de fingir para caer bien.",
        "Tengo que pensar en qué expresiones faciales debería poner.",
        "Ajusto mi lenguaje corporal o mi tono de voz para agradar a la otra persona.",
        "Practico mis expresiones faciales o mi postura para parecer más seguro o accesible.",
        "Sé cuándo es mi turno de hablar en una conversación.",
        "Tengo que obligarme a hacer contacto visual con la gente.",
        "Trato de controlar mis emociones para no incomodar a los demás.",
        "Cuando estoy con otras personas, me siento como si estuviera interpretando un papel o actuando.",
        "Tengo que recordarme a mí mismo que debo sonreír cuando alguien me cuenta algo agradable.",
        "Me resulta fácil y natural mantener una conversación fluida.",
        "Copio el comportamiento, los gestos o las frases de otras personas para encajar.",
        "Me esfuerzo conscientemente por no hablar demasiado sobre mis propios intereses.",
        "Pienso de antemano sobre los temas de conversación que podría tocar antes de una reunión social.",
        "Suelo analizar las situaciones sociales después de que ocurren para ver si me comporté de manera adecuada.",
        "Intento ocultar mis rarezas o peculiaridades a los demás.",
        "Uso frases ensayadas o guiones mentales cuando hablo con personas.",
        "En situaciones sociales me siento relajado y espontáneo sin tener que pensar en cómo actúo.",
        "Miro cómo actúan los demás para saber cómo debo reaccionar yo.",
        "Finjo interés en lo que la otra persona está diciendo solo para mantener la armonía.",
        "Me cuesta muy poco trabajo relacionarme con personas nuevas.",
        "Me siento agotado física y mentalmente después de pasar tiempo socializando.",
        "Puedo ser completamente yo mismo cuando estoy con otras personas.",
        "Hago un gran esfuerzo por ocultar mi malestar o incomodidad en lugares concurridos o ruidosos."
    )

    val preguntasRbq2a = listOf(
        "¿Te cuesta cambiar de una actividad a otra a menos que hayas sido avisado con anticipación?",
        "¿Ordenas o alineas objetos de una manera muy específica o con un patrón estricto?",
        "¿Repites ciertos movimientos con las manos o el cuerpo (como aletear, mecerte o tronarte los dedos) cuando estás concentrado o emocionado?",
        "¿Prefieres comer siempre la misma comida o seguir exactamente el mismo menú cada día?",
        "¿Hay temas, materias o pasatiempos específicos que te apasionan tanto que puedes pasar horas investigando sobre ellos?",
        "¿Te incomoda o angustia si cambian imprevistamente los horarios de clases, reuniones o actividades cotidianas?",
        "¿Sueles seguir exactamente la misma ruta o camino para ir a la universidad, trabajo o lugares habituales?",
        "¿Te gusta tocar, oler o explorar texturas de objetos de una forma particular y repetitiva?",
        "¿Tienes rituales o pasos obligatorios antes de empezar a estudiar, trabajar o ir a dormir?",
        "¿Te cuesta tolerar que muevan tus pertenencias o cambien el orden de tu espacio personal?",
        "¿Haces preguntas sobre el mismo tema una y otra vez, incluso si ya conoces la respuesta?",
        "¿Te molestan intensamente ruidos cotidianos específicos (como ruidos de masticar, luces parpadeantes o murmullos)?",
        "¿Prefieres que las conversaciones se enfoquen principalmente en tus áreas de interés?",
        "¿Revisas cosas repetidamente (puertas, cerrojos, mochilas, alarmas) más de lo necesario?",
        "¿Te resulta difícil detener una actividad en la que estás inmerso hasta que sientes que quedó 'perfecta'?",
        "¿Coleccionas o acumulas objetos específicos que para otras personas podrían parecer poco útiles?",
        "¿Te sientes incómodo o irritado si alguien interrumpe una rutina que tenías planificada para tu día?",
        "¿Sueles notar detalles minuciosos del entorno que la mayoría de la gente pasa por alto?",
        "¿Prefieres actividades predecibles y estructuradas por sobre planes espontáneos o improvisados?",
        "¿Tienes frases, citas de series o sonidos que repites mentalmente o en voz alta con frecuencia?"
    )

    init {
        cargarProgreso()
        // Recuperar el resultado ya obtenido, sin volver a ejecutar otro motor.
        if (todasLasSeccionesCompletadas()) restaurarResultado()
    }

    private fun obtenerRangoValido(idSeccion: Int): IntRange = when (idSeccion) {
        1 -> 1..7
        2 -> 1..3
        else -> IntRange.EMPTY
    }

    fun esRespuestaValida(idSeccion: Int, idPregunta: Int, valor: Int): Boolean {
        return idPregunta in 1..obtenerTotalPreguntas(idSeccion) &&
                valor in obtenerRangoValido(idSeccion)
    }

    fun guardarRespuesta(idSeccion: Int, idPregunta: Int, valor: Int) {
        if (!esRespuestaValida(idSeccion, idPregunta, valor)) {
            Log.w("HabiTAR_Validacion", "Se rechazó una respuesta inválida.")
            return
        }

        val valorAnterior = obtenerRespuestaActual(idSeccion, idPregunta)
        val editor = prefs.edit()
        when (idSeccion) {
            1 -> {
                respuestasCatq[idPregunta] = valor
                editor.putInt("catq_p_$idPregunta", valor)
            }
            2 -> {
                respuestasRbq2a[idPregunta] = valor
                editor.putInt("rbq2a_p_$idPregunta", valor)
            }
            else -> return
        }

        // Un cambio requiere volver a confirmar la sección.
        if (valorAnterior != valor) {
            editor.putBoolean("seccion_${idSeccion}_completada", false)
            sincronizacion?.cancel()
            perfilResultado = null
            origenResultado = null
            editor.remove(claveResultado)
        }
        editor.putBoolean("tiene_progreso_guardado", true)
        editor.apply()
    }

    fun obtenerRespuestaActual(idSeccion: Int, idPregunta: Int): Int? {
        val valor = obtenerMapaRespuestas(idSeccion)[idPregunta] ?: return null
        return valor.takeIf { esRespuestaValida(idSeccion, idPregunta, it) }
    }

    fun obtenerPreguntasPendientes(idSeccion: Int): List<Int> {
        return (1..obtenerTotalPreguntas(idSeccion)).filter { idPregunta ->
            obtenerRespuestaActual(idSeccion, idPregunta) == null
        }
    }

    // Los identificadores comienzan en 1; los índices de navegación en 0.
    fun obtenerPrimerIndiceSinResponder(idSeccion: Int): Int {
        return obtenerPreguntasPendientes(idSeccion).firstOrNull()?.minus(1) ?: 0
    }

    fun puedeConfirmarSeccion(idSeccion: Int): Boolean {
        val totalEsperado = when (idSeccion) {
            1 -> 25
            2 -> 20
            else -> return false
        }
        return obtenerTotalPreguntas(idSeccion) == totalEsperado &&
                obtenerPreguntasPendientes(idSeccion).isEmpty()
    }

    fun marcarSeccionCompletada(idSeccion: Int): Boolean {
        if (!puedeConfirmarSeccion(idSeccion)) {
            Log.w("HabiTAR_Validacion", "No se puede confirmar una sección incompleta.")
            return false
        }
        prefs.edit().putBoolean("seccion_${idSeccion}_completada", true).apply()
        return true
    }

    fun estaSeccionCompletada(idSeccion: Int): Boolean {
        return puedeConfirmarSeccion(idSeccion) &&
                prefs.getBoolean("seccion_${idSeccion}_completada", false)
    }

    fun todasLasSeccionesCompletadas(): Boolean {
        return estaSeccionCompletada(1) && estaSeccionCompletada(2)
    }

    fun obtenerCantidadRespondidas(idSeccion: Int): Int {
        return obtenerTotalPreguntas(idSeccion) - obtenerPreguntasPendientes(idSeccion).size
    }

    fun obtenerTotalPreguntas(idSeccion: Int): Int = obtenerPreguntas(idSeccion).size

    fun obtenerPreguntas(idSeccion: Int): List<String> = when (idSeccion) {
        1 -> preguntasCatq
        2 -> preguntasRbq2a
        else -> emptyList()
    }

    fun obtenerMapaRespuestas(idSeccion: Int): Map<Int, Int> = when (idSeccion) {
        1 -> respuestasCatq
        2 -> respuestasRbq2a
        else -> emptyMap()
    }

    fun setAyudaVisible(visible: Boolean) {
        mostrarAyudaBottomSheet = visible
    }

    fun reiniciarProgreso() {
        sincronizacion?.cancel()
        respuestasCatq.clear()
        respuestasRbq2a.clear()
        perfilResultado = null
        origenResultado = null
        prefs.edit().clear().apply()
    }

    private fun crearPerfil(puntajes: PuntajesScreening): PerfilOrientacion {
        // Los puntajes ya fueron calculados por el motor elegido.
        val mediaComp = puntajes.catqCompensacion.toFloat() / 9f

        val (nivelComp, colorComp, descComp) = when {
            mediaComp < 3.5f -> Triple("Baja", 0xFF798E9C, "Te desenvuelves de forma espontánea en situaciones sociales.")
            mediaComp <= 5.2f -> Triple("Moderada", 0xFFD99B43, "A veces adaptas tu forma de actuar según el entorno.")
            else -> Triple("Alta", 0xFF5E5A80, "Preparas o ajustas lo que haces para sentirte cómodo/a.")
        }
        val progresoComp = ((mediaComp - 1f) / 6f).coerceIn(0.12f, 0.95f)

        val mediaMasc = puntajes.catqEnmascaramiento.toFloat() / 8f

        val (nivelMasc, colorMasc, descMasc) = when {
            mediaMasc < 3.5f -> Triple("Baja", 0xFF798E9C, "Rara vez sientes la necesidad de controlar cómo te perciben.")
            mediaMasc <= 5.2f -> Triple("Moderada", 0xFFD99B43, "Atención a tus gestos y expresiones frente a otros.")
            else -> Triple("Alta", 0xFF5E5A80, "Monitoreas de forma constante cómo te muestras ante los demás.")
        }
        val progresoMasc = ((mediaMasc - 1f) / 6f).coerceIn(0.12f, 0.95f)

        val mediaRutinas = puntajes.rbqRutinas.toFloat()

        val (nivelRut, colorRut, descRut) = when {
            mediaRutinas < 1.6f -> Triple("Baja", 0xFF798E9C, "Te adaptas con facilidad a variaciones en tus rutinas.")
            mediaRutinas <= 2.2f -> Triple("Moderada", 0xFFD99B43, "Los cambios inesperados te piden más energía.")
            else -> Triple("Alta", 0xFF5E5A80, "Preferencia muy marcada por la predictibilidad y estructura.")
        }
        val progresoRut = ((mediaRutinas - 1f) / 2f).coerceIn(0.12f, 0.95f)

        val mediaMotor = puntajes.rbqMotor.toFloat()

        val (nivelMot, colorMot, descMot) = when {
            mediaMotor < 1.6f -> Triple("Baja", 0xFF798E9C, "Aparece poco en tus respuestas.")
            mediaMotor <= 2.2f -> Triple("Moderada", 0xFFD99B43, "Aparecen en ciertas ocasiones de concentración o emoción.")
            else -> Triple("Alta", 0xFF5E5A80, "Presentes de forma habitual en momentos de concentración o descanso.")
        }
        val progresoMot = ((mediaMotor - 1f) / 2f).coerceIn(0.12f, 0.95f)

        return PerfilOrientacion(
            esfuerzoSocial = SubescalaResultado("Esfuerzo por adaptarte en lo social", nivelComp, colorComp, progresoComp, descComp),
            cuidarMuestras = SubescalaResultado("Cuidar cómo te muestras", nivelMasc, colorMasc, progresoMasc, descMasc),
            preferenciaPredecible = SubescalaResultado("Preferencia por lo predecible", nivelRut, colorRut, progresoRut, descRut),
            movimientosRepetidos = SubescalaResultado("Movimientos o acciones repetidas", nivelMot, colorMot, progresoMot, descMot)
        )
    }

    /** El procesamiento pertenece al ciclo de vida de la pantalla (LaunchedEffect). */
    suspend fun procesarResultadosConBackend(): Boolean = mutexProcesamiento.withLock {
        if (!todasLasSeccionesCompletadas()) return@withLock false
        if (perfilResultado != null && origenResultado != null) return@withLock true

        val catq = respuestasCatq.toMap()
        val rbq = respuestasRbq2a.toMap()
        if (catq.keys != (1..25).toSet() || catq.values.any { it !in 1..7 } ||
            rbq.keys != (1..20).toSet() || rbq.values.any { it !in 1..3 }) {
            return@withLock false
        }
        val request = ScreeningRequest(
            user_id = "USR-APP-LOCAL",
            catq = RespuestasCatq(catq.mapKeys { it.key.toString() }),
            rbq2a = RespuestasRbq2a(rbq.mapKeys { it.key.toString() })
        )

        // El backend es el motor principal. Un fallo de red, HTTP, contrato o timeout
        // activa el motor local. No se calculan puntajes locales en el camino exitoso.
        val remoto = try {
            withTimeoutOrNull(25_000L) {
                convertirRespuesta(ScreeningApiService.procesarScreening(request), request.user_id)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Log.w("HabiTAR_Backend", "Screening remoto no disponible o inválido.")
            null
        }
        val origen = if (remoto != null) OrigenPuntajes.BACKEND else OrigenPuntajes.LOCAL
        if (remoto == null) Log.i("HabiTAR_Backend", "Activando cálculo local de respaldo.")
        val puntajes = remoto ?: MotorPuntajesScreening.calcular(catq, rbq)

        // Nunca publicar un resultado de respuestas que hayan cambiado durante la consulta.
        if (!todasLasSeccionesCompletadas() || catq != respuestasCatq || rbq != respuestasRbq2a) {
            return@withLock false
        }
        guardarResultado(puntajes, origen)
        Log.i("HabiTAR_Backend", "Origen del resultado: ${origen.name}")

        // Conservamos la sincronización preexistente solo para sesión activa.
        // No retrasa el perfil, no recalcula puntajes y no reintenta automáticamente.
        sincronizacion?.cancel()
        sincronizacion = viewModelScope.launch {
            try {
                withTimeoutOrNull(5_000L) { guardarEnSupabaseSiDisponible(puntajes) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Log.w("HabiTAR_Supabase", "No se pudo sincronizar el resultado.")
            }
        }
        true
    }

    private fun convertirRespuesta(respuesta: ScreeningResponse, idEsperado: String): PuntajesScreening {
        require(respuesta.user_id == idEsperado)
        val c = requireNotNull(respuesta.catq_result)
        val r = requireNotNull(respuesta.rbq2a_result)
        return PuntajesScreening(c.total_score, c.compensation_score, c.masking_score,
            c.assimilation_score, r.total_mean, r.repetitive_motor_mean, r.insistence_on_sameness_mean)
    }

    // Huella de integridad de la caché (no es anonimización ni cifrado).
    private fun firmaRespuestas(): String {
        val datos = (1..25).joinToString(",") { respuestasCatq.getValue(it).toString() } +
                ":" + (1..20).joinToString(",") { respuestasRbq2a.getValue(it).toString() }
        return java.security.MessageDigest.getInstance("SHA-256")
            .digest(datos.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    private fun guardarResultado(p: PuntajesScreening, origen: OrigenPuntajes) {
        val registro = listOf(MotorPuntajesScreening.VERSION, firmaRespuestas(), origen.name,
            p.catqTotal, p.catqCompensacion, p.catqEnmascaramiento, p.catqAsimilacion,
            p.rbqMedia, p.rbqMotor, p.rbqRutinas).joinToString("|")
        prefs.edit().putString(claveResultado, registro).apply()
        origenResultado = origen
        perfilResultado = crearPerfil(p)
    }

    private fun restaurarResultado() {
        val guardado = prefs.getString(claveResultado, null) ?: return
        try {
            val campos = guardado.split('|')
            require(campos.size == 10 && campos[0] == MotorPuntajesScreening.VERSION && campos[1] == firmaRespuestas())
            val origen = OrigenPuntajes.valueOf(campos[2])
            val p = PuntajesScreening(campos[3].toInt(), campos[4].toInt(), campos[5].toInt(),
                campos[6].toInt(), campos[7].toDouble(), campos[8].toDouble(), campos[9].toDouble())
            origenResultado = origen
            perfilResultado = crearPerfil(p)
        } catch (_: Exception) {
            // Caché incompatible o incompleta: el flujo vuelve al backend-first.
            prefs.edit().remove(claveResultado).apply()
            origenResultado = null
            perfilResultado = null
        }
    }

    private suspend fun guardarEnSupabaseSiDisponible(p: PuntajesScreening) {
        val userId = SupabaseConfig.client.auth.currentUserOrNull()?.id ?: return
        val registro = ScreeningResultadoSupabase(
            id_usuario = userId,
            catq_total = p.catqTotal,
            catq_compensacion = p.catqCompensacion,
            catq_enmascaramiento = p.catqEnmascaramiento,
            catq_asimilacion = p.catqAsimilacion,
            rbq2a_media = p.rbqMedia,
            rbq2a_motor = p.rbqMotor,
            rbq2a_rutinas = p.rbqRutinas,
            resumen_orientacion = "CAT-Q Total: ${p.catqTotal}/175 | RBQ-2A Media: ${"%.2f".format(java.util.Locale.US, p.rbqMedia)}"
        )
        SupabaseConfig.client.from("screening_resultados").insert(registro)
    }

    private fun cargarProgreso() {
        // Recuperar únicamente respuestas válidas.
        for (i in 1..preguntasCatq.size) {
            if (prefs.contains("catq_p_$i")) {
                val valor = prefs.getInt("catq_p_$i", 0)
                if (esRespuestaValida(1, i, valor)) {
                    respuestasCatq[i] = valor
                }
            }
        }
        for (i in 1..preguntasRbq2a.size) {
            if (prefs.contains("rbq2a_p_$i")) {
                val valor = prefs.getInt("rbq2a_p_$i", 0)
                if (esRespuestaValida(2, i, valor)) {
                    respuestasRbq2a[i] = valor
                }
            }
        }
    }
}
