package com.example.habitar.features.autoconocimiento

import org.junit.Assert.assertEquals
import org.junit.Test

class MotorPuntajesScreeningTest {
    private fun catq(v: Int) = (1..25).associateWith { v }
    private fun rbq(v: Int) = (1..20).associateWith { v }

    @Test fun respuestasIntermedias() {
        assertEquals(PuntajesScreening(100, 36, 32, 32, 2.0, 2.0, 2.0),
            MotorPuntajesScreening.calcular(catq(4), rbq(2)))
    }

    @Test fun minimoConInversion() {
        assertEquals(PuntajesScreening(25, 9, 8, 8, 1.0, 1.0, 1.0),
            MotorPuntajesScreening.calcular(catq(1).mapValues { (i,v) -> if (i in setOf(3,12,19,22,24)) 7 else v }, rbq(1)))
    }

    @Test fun maximoConInversion() {
        assertEquals(PuntajesScreening(175, 63, 56, 56, 3.0, 3.0, 3.0),
            MotorPuntajesScreening.calcular(catq(7).mapValues { (i,v) -> if (i in setOf(3,12,19,22,24)) 1 else v }, rbq(3)))
    }

    @Test fun vectorMixtoReferenciaPython() {
        assertEquals(PuntajesScreening(100, 33, 30, 37, 1.95, 1.83, 2.12),
            MotorPuntajesScreening.calcular((1..25).associateWith { (it-1)%7+1 }, (1..20).associateWith { (it-1)%3+1 }))
    }

    @Test fun normalizaCuatroEnRbqComoPython() {
        assertEquals(MotorPuntajesScreening.calcular(catq(4), rbq(3)), MotorPuntajesScreening.calcular(catq(4), rbq(4)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaCatqIncompleto() { MotorPuntajesScreening.calcular(catq(4) - 25, rbq(2)) }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaRbqConIdentificadorErroneo() { MotorPuntajesScreening.calcular(catq(4), (rbq(2) - 20) + (21 to 2)) }

    @Test(expected = IllegalArgumentException::class)
    fun rechazaValorFueraDeRango() { MotorPuntajesScreening.calcular(catq(8), rbq(2)) }
}