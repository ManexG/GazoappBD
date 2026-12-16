package com.example.gazoapp.logic

import com.example.gazoapp.model.Ubicacion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeteccionCargaTest {
    private val estacion = Ubicacion(20.0, -102.0)
    private val estaciones = mapOf(7 to estacion)
    // ~0.000009° ≈ 1 m de latitud.
    private fun a(metros: Double, precision: Float? = 5f) = Ubicacion(20.0 + metros * 0.000009, -102.0, precision)
    private fun min(m: Int) = m * 60_000L

    @Test
    fun permanenciaValidaDetectaCargaAlSalir() {
        val d = DeteccionCarga()
        assertNull(d.procesar(a(10.0), min(0), estaciones))
        assertNull(d.procesar(a(10.0), min(5), estaciones))
        assertEquals(DeteccionCarga.CargaProbable(7, min(0), min(6)), d.procesar(a(200.0), min(6), estaciones))
    }

    @Test
    fun pasoRapidoNoEsCarga() {
        val d = DeteccionCarga()
        d.procesar(a(10.0), min(0), estaciones)
        assertNull(d.procesar(a(200.0), min(1), estaciones))
    }

    @Test
    fun permanenciaLargaNoEsCarga() {
        val d = DeteccionCarga()
        d.procesar(a(10.0), min(0), estaciones)
        assertNull(d.procesar(a(200.0), min(30), estaciones))
    }

    @Test
    fun ruidoEntre50y80mNoCuentaComoSalida() {
        val d = DeteccionCarga()
        d.procesar(a(10.0), min(0), estaciones)
        assertNull(d.procesar(a(65.0), min(4), estaciones))
        assertEquals(7, d.procesar(a(200.0), min(6), estaciones)?.estacionId)
    }

    @Test
    fun lecturaImprecisaSeIgnora() {
        val d = DeteccionCarga()
        d.procesar(a(10.0), min(0), estaciones)
        assertNull(d.procesar(a(200.0, precision = 120f), min(5), estaciones))
        assertEquals(7, d.procesar(a(200.0), min(6), estaciones)?.estacionId)
    }
}
