package com.example.gazoapp.logic

import com.example.gazoapp.model.Ruta
import com.example.gazoapp.model.Ubicacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeguimientoRutaTest {

    // Recta hacia el este sobre el ecuador: 0.001 grados son unos 111 m.
    private val inicio = Ubicacion(0.0, 0.0)
    private val medio = Ubicacion(0.0, 0.005)
    private val fin = Ubicacion(0.0, 0.010)
    private val seguimiento = SeguimientoRuta(fin, Ruta(1.0, 10.0, listOf(inicio, medio, fin)), 0)

    private val desviada = Ubicacion(0.001, 0.002) // ~111 m al norte

    @Test
    fun recortaLoRecorrido() {
        val paso = seguimiento.procesar(Ubicacion(0.0001, 0.0075), 1_000)!!

        assertEquals(0.25, paso.restante.distanciaKm, 0.01)
        assertEquals(2.5, paso.restante.duracionMinutos, 0.1)
        assertEquals(fin, paso.restante.puntos.last())
        assertEquals(2, paso.restante.puntos.size)
        assertFalse(paso.fueraDeRuta)
    }

    @Test
    fun recalculaConDosLecturasFueraSeguidas() {
        assertFalse(seguimiento.procesar(desviada, 40_000)!!.recalcular)
        assertFalse(seguimiento.procesar(Ubicacion(0.0, 0.002), 42_000)!!.recalcular)
        assertFalse(seguimiento.procesar(desviada, 44_000)!!.recalcular)
        assertTrue(seguimiento.procesar(desviada, 46_000)!!.recalcular)
    }

    @Test
    fun respetaElIntervaloEntreSolicitudes() {
        seguimiento.procesar(desviada, 10_000)
        assertFalse(seguimiento.procesar(desviada, 29_000)!!.recalcular)
        assertTrue(seguimiento.procesar(desviada, 30_000)!!.recalcular)
        seguimiento.procesar(desviada, 40_000)
        assertFalse(seguimiento.procesar(desviada, 59_000)!!.recalcular)
        assertTrue(seguimiento.procesar(desviada, 60_000)!!.recalcular)
    }

    @Test
    fun ignoraLecturasImprecisas() {
        assertNull(seguimiento.procesar(desviada.copy(precisionMetros = 80f), 40_000))
        assertFalse(seguimiento.procesar(desviada, 41_000)!!.recalcular)
    }

    @Test
    fun laLlegadaExigeDosLecturas() {
        assertFalse(seguimiento.procesar(Ubicacion(0.0, 0.0099), 1_000)!!.llego)
        assertTrue(seguimiento.procesar(fin, 3_000)!!.llego)
    }
}
