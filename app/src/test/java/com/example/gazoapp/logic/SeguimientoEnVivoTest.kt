package com.example.gazoapp.logic

import com.example.gazoapp.model.Gasolinera
import com.example.gazoapp.model.Ruta
import com.example.gazoapp.model.Ubicacion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class SeguimientoEnVivoTest {

    private val inicio = Ubicacion(0.0, 0.0)
    private val fin = Ubicacion(0.0, 0.010)
    private val desviada = Ubicacion(0.001, 0.002)
    private val ruta = Ruta(1.0, 10.0, listOf(inicio, fin))
    private val estacion = Gasolinera(
        id = 7, nombre = "G", direccion = "d", municipio = "m",
        distanciaDesvioIdaKm = 0.0, latitud = 0.0, longitud = 0.010
    )

    private val gps = Channel<Ubicacion>(Channel.UNLIMITED)
    private val visitadas = mutableListOf<Int>()
    private var reloj = 0L
    private var fallaRutas: String? = null

    private fun TestScope.crear() = SeguimientoEnVivo(
        scope = backgroundScope,
        ubicaciones = { gps.receiveAsFlow() },
        trazar = { _, _, alternativas ->
            fallaRutas?.let { throw IOException(it) }
            if (alternativas) listOf(ruta, ruta.copy(distanciaKm = 2.0)) else listOf(ruta)
        },
        marcarVisitada = { visitadas.add(it) },
        ahoraMs = { reloj }
    )

    private fun TestScope.leer(u: Ubicacion) {
        gps.trySend(u)
        runCurrent()
    }

    private fun SeguimientoEnVivo.enRuta() = estado.value as EstadoSeguimiento.EnRuta

    @Test
    fun alLlegarMarcaLaVisita() = runTest {
        val s = crear()
        s.iniciar(estacion)
        leer(inicio)
        leer(fin)
        leer(fin)

        assertEquals(EstadoSeguimiento.Llegada(7), s.estado.value)
        assertEquals(listOf(7), visitadas)
    }

    @Test
    fun siElRecalculoFallaConservaLaRuta() = runTest {
        val s = crear()
        s.iniciar(estacion)
        leer(inicio)
        fallaRutas = "Sin internet."
        reloj = 31_000
        leer(desviada)
        leer(desviada)

        assertEquals(ruta, s.enRuta().ruta)
        assertEquals("Sin ruta nueva. Sin internet.", s.enRuta().aviso)
    }

    @Test
    fun otraRutaOfreceAlternativasYPermiteElegir() = runTest {
        val s = crear()
        s.iniciar(estacion)
        leer(inicio)
        s.otraRuta()
        runCurrent()
        val segunda = s.enRuta().alternativas[1]
        s.elegirRuta(segunda)

        assertEquals(segunda, s.enRuta().ruta)
        assertEquals(emptyList<Ruta>(), s.enRuta().alternativas)
    }

    @Test
    fun informaElErrorDelGpsYDeUbicacionFaltante() = runTest {
        val s = SeguimientoEnVivo(
            backgroundScope, { flow { throw IOException("El GPS está apagado.") } },
            { _, _, _ -> listOf(ruta) }, {}
        )
        s.iniciar(estacion)
        runCurrent()
        assertEquals(EstadoSeguimiento.Error("El GPS está apagado."), s.estado.value)

        s.iniciar(estacion.copy(latitud = null))
        assertEquals(
            EstadoSeguimiento.Error("Esta gasolinera no tiene ubicación registrada."),
            s.estado.value
        )
    }
}
