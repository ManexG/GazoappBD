package com.example.gazoapp.data.remote

import com.example.gazoapp.model.Ruta
import com.example.gazoapp.model.Ubicacion
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ClienteOrsTest {

    private val servidor = MockWebServer().apply { start() }
    private val cliente = ClienteOrs("token-prueba", servidor.url("/").toString())
    private val origen = Ubicacion(21.88, -102.29)
    private val destino = Ubicacion(21.89, -102.27)

    @After
    fun cerrar() = servidor.shutdown()

    private fun trazar(cuerpo: String, codigo: Int = 200, alternativas: Boolean = false): List<Ruta> {
        servidor.enqueue(MockResponse().setResponseCode(codigo).setBody(cuerpo))
        return runBlocking { cliente.trazar(origen, destino, alternativas) }
    }

    private fun mensaje(cuerpo: String, codigo: Int = 200) =
        assertThrows(Exception::class.java) { trazar(cuerpo, codigo) }.message

    private val dosRutas = """{"type":"FeatureCollection","features":[
        {"geometry":{"type":"LineString","coordinates":[[-102.29,21.88],[-102.27,21.89]]},
         "properties":{"summary":{"distance":2500.0,"duration":300.0}}},
        {"geometry":{"type":"LineString","coordinates":[[-102.29,21.88],[-102.28,21.9],[-102.27,21.89]]},
         "properties":{"summary":{"distance":3000.0,"duration":360.0}}}]}"""

    @Test
    fun mandaLongitudPrimeroYConvierteLaRespuesta() {
        val rutas = trazar(dosRutas)

        assertEquals(Ruta(2.5, 5.0, listOf(origen, destino)), rutas.first())
        assertEquals(2, rutas.size)
        val peticion = servidor.takeRequest()
        assertEquals("/v2/directions/driving-car/geojson", peticion.path)
        assertEquals("token-prueba", peticion.getHeader("Authorization"))
        val cuerpo = peticion.body.readUtf8()
        assertEquals("""{"coordinates":[[-102.29,21.88],[-102.27,21.89]]}""", cuerpo)
        assertFalse(cuerpo.contains("alternative_routes"))
    }

    @Test
    fun pideRutasAlternativas() {
        trazar(dosRutas, alternativas = true)

        assertTrue(
            servidor.takeRequest().body.readUtf8()
                .contains(""""alternative_routes":{"target_count":3}""")
        )
    }

    @Test
    fun informaLosErrores() {
        assertEquals("No se encontró una ruta.", mensaje("""{"features":[]}"""))
        assertEquals(
            "No hay una calle cerca del origen o del destino (fuera de cobertura).",
            mensaje("""{"error":{"code":2010,"message":"x"}}""", 404)
        )
        assertEquals("No hay ruta entre esos dos puntos.", mensaje("""{"error":{"code":2009}}""", 404))
        assertEquals(
            "La clave de rutas no es válida o agotó su cuota diaria.",
            mensaje("""{"error":"Access to this API has been disallowed"}""", 403)
        )
        assertEquals("Demasiadas consultas de rutas. Intenta en un minuto.", mensaje("", 429))
        assertEquals("El servicio de rutas respondió con error 500.", mensaje("<html>", 500))
    }

    @Test
    fun sinTokenOConCoordenadasMalasNoConsulta() {
        assertThrows(IllegalStateException::class.java) {
            runBlocking { ClienteOrs("", servidor.url("/").toString()).trazar(origen, destino) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { cliente.trazar(Ubicacion(200.0, 0.0), destino) }
        }
        assertEquals(0, servidor.requestCount)
    }
}
