package com.example.gazoapp.data.remote

import com.example.gazoapp.model.ResultadoInegi
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ClienteInegiTest {

    private val servidor = MockWebServer().apply { start() }
    private val cliente = ClienteInegi("token-prueba", servidor.url("/").toString())

    @After
    fun cerrar() = servidor.shutdown()

    private fun buscar(cuerpo: String, codigo: Int = 200): List<ResultadoInegi> {
        servidor.enqueue(MockResponse().setResponseCode(codigo).setBody(cuerpo))
        return runBlocking { cliente.buscar("01") }
    }

    private fun mensaje(cuerpo: String, codigo: Int = 200) =
        assertThrows(Exception::class.java) { buscar(cuerpo, codigo) }.message

    @Test
    fun mapeaLaRespuestaYDescartaRegistrosSinId() {
        val resultados = buscar(
            """[{"Id":"7","Nombre":" GAS UNO ","Tipo_vialidad":"AVENIDA","Calle":"CENTRAL",
                "Num_Exterior":"","Colonia":"LOMAS","CP":"20000",
                "Ubicacion":"AGUASCALIENTES,Aguascalientes,AGUASCALIENTES",
                "Latitud":"21.5","Longitud":"-102.25"},
               {"Nombre":"SIN ID"},
               {"Id":"8","Nombre":"GAS DOS"}]"""
        )

        assertEquals(
            listOf(
                ResultadoInegi("7", "GAS UNO", "AVENIDA CENTRAL, LOMAS, CP 20000", "Aguascalientes", 21.5, -102.25),
                ResultadoInegi("8", "GAS DOS", "Sin dirección", "Sin municipio", null, null)
            ),
            resultados
        )
        assertEquals(
            "/BuscarAreaAct/01/0/0/0/0/0/0/0/468411/0/1/5000/0/token-prueba",
            servidor.takeRequest().path
        )
    }

    @Test
    fun sinResultadosDevuelveListaVacia() {
        assertEquals(emptyList<ResultadoInegi>(), buscar("\"No hay resultados. \""))
    }

    @Test
    fun informaLosErrores() {
        assertEquals("No autorizado.", mensaje("\"No autorizado.\""))
        assertEquals("Se agotó la cuota de consultas a INEGI.", mensaje("", 429))
        assertEquals("INEGI respondió con error 500.", mensaje("", 500))
        assertEquals("Respuesta inesperada de INEGI.", mensaje("<html>"))
    }

    @Test
    fun rechazaEntidadInvalidaSinConsultar() {
        assertThrows(IllegalArgumentException::class.java) { runBlocking { cliente.buscar("33") } }
        assertEquals(0, servidor.requestCount)
    }

    @Test
    fun cercanasArmaLaRutaYDescartaNegociosQueNoSonGasolineras() {
        servidor.enqueue(
            MockResponse().setBody(
                """[{"Id":"1","Nombre":"GAS UNO","Clase_actividad":"Comercio al por menor de gasolina y diésel"},
                   {"Id":"2","Nombre":"TALLER GASOLINA","Clase_actividad":"Reparación mecánica en general"}]"""
            )
        )

        val resultados = runBlocking { cliente.cercanas(20.06, -102.72, 5000) }

        assertEquals(listOf("1"), resultados.map { it.idInegi })
        assertEquals("/Buscar/gasolina/20.06,-102.72/5000/token-prueba", servidor.takeRequest().path)
    }

    @Test
    fun cercanasRechazaBusquedasInvalidasSinConsultar() {
        assertThrows(IllegalArgumentException::class.java) { runBlocking { cliente.cercanas(91.0, 0.0, 100) } }
        assertThrows(IllegalArgumentException::class.java) { runBlocking { cliente.cercanas(20.0, -102.0, 5001) } }
        assertEquals(0, servidor.requestCount)
    }
}
