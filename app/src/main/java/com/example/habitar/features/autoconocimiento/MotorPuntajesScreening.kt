package com.example.habitar.features.autoconocimiento

import java.math.BigDecimal
import java.math.RoundingMode

/** Contrato numérico compartido con el backend; no representa un diagnóstico. */
data class PuntajesScreening(
    val catqTotal: Int,
    val catqCompensacion: Int,
    val catqEnmascaramiento: Int,
    val catqAsimilacion: Int,
    val rbqMedia: Double,
    val rbqMotor: Double,
    val rbqRutinas: Double
) {
    init {
        require(catqTotal in 25..175)
        require(catqCompensacion in 9..63 && catqEnmascaramiento in 8..56 && catqAsimilacion in 8..56)
        require(catqTotal == catqCompensacion + catqEnmascaramiento + catqAsimilacion)
        require(listOf(rbqMedia, rbqMotor, rbqRutinas).all { it.isFinite() && it in 1.0..3.0 })
    }
}

enum class OrigenPuntajes { BACKEND, LOCAL }

/**
 * Réplica técnica de catq.py y rbq2a.py del commit e39c6fa.
 * La correspondencia de los ítems adaptados y la validez metodológica
 * requieren aprobación del equipo. No modifica los instrumentos del backend.
 */
object MotorPuntajesScreening {
    const val VERSION = "e39c6fa-scoring-v1"
    private val compensacion = setOf(1, 4, 5, 8, 11, 14, 17, 20, 23)
    private val enmascaramiento = setOf(2, 6, 9, 12, 15, 18, 21, 24)
    private val asimilacion = setOf(3, 7, 10, 13, 16, 19, 22, 25)
    private val inversos = setOf(3, 12, 19, 22, 24)
    private val motor = setOf(1, 2, 4, 5, 6, 8)
    private val rutinas = setOf(11, 12, 13, 14, 15, 16, 17, 18)

    fun calcular(catq: Map<Int, Int>, rbq: Map<Int, Int>): PuntajesScreening {
        require(catq.keys == (1..25).toSet() && catq.values.all { it in 1..7 })
        require(rbq.keys == (1..20).toSet() && rbq.values.all { it in 1..4 })
        val c = catq.mapValues { (i, v) -> if (i in inversos) 8 - v else v }
        // Python normaliza el valor 4 a 3; Android conserva su UI de 1 a 3.
        val r = rbq.mapValues { (_, v) -> minOf(v, 3) }
        fun suma(items: Set<Int>) = items.sumOf { c.getValue(it) }
        fun media(items: Set<Int>) = redondearPython(items.sumOf { r.getValue(it) }.toDouble() / items.size)
        return PuntajesScreening(
            catqTotal = c.values.sum(),
            catqCompensacion = suma(compensacion),
            catqEnmascaramiento = suma(enmascaramiento),
            catqAsimilacion = suma(asimilacion),
            rbqMedia = media((1..20).toSet()),
            rbqMotor = media(motor),
            rbqRutinas = media(rutinas)
        )
    }

    // BigDecimal(Double) conserva el valor binario, igual que round(x, 2) de Python
    // para las medias de estos instrumentos (incluidos empates exactos).
    private fun redondearPython(valor: Double): Double =
        BigDecimal(valor).setScale(2, RoundingMode.HALF_EVEN).toDouble()
}
