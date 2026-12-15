package com.example.gazoapp.data

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gazoapp.data.local.GazoDatabase
import com.example.gazoapp.model.TipoCombustible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class RepositorioGazoRoomTest {

    private lateinit var db: GazoDatabase
    private lateinit var repo: RepositorioGazo

    // Precisión de milisegundos: es la que guarda el convertidor de fechas.
    private val fecha = LocalDateTime.of(2026, 3, 14, 9, 26, 53, 589_000_000)

    @Before
    fun abrirBaseEnMemoria() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(contexto, GazoDatabase::class.java)
            .setDriver(AndroidSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
        repo = RepositorioGazoRoom(db)
    }

    @After
    fun cerrarBase() {
        db.close()
    }

    private suspend fun nuevaEstacion(
        nombre: String = "Estación Prueba",
        regular: Double? = 23.50,
        premium: Double? = null,
        diesel: Double? = null
    ) = repo.agregarGasolinera(
        nombre = nombre,
        direccion = "Calle 1",
        municipio = "Centro",
        distanciaDesvioIdaKm = 2.0,
        precioRegular = regular,
        precioPremium = premium,
        precioDiesel = diesel,
        fecha = fecha
    )

    // CRUD

    @Test
    fun agregarYLeerGasolinera() = runTest {
        val guardada = nuevaEstacion(nombre = "  Estación A  ", premium = 25.4)

        assertNotNull(guardada)
        assertTrue(guardada!!.id > 0)
        val leida = repo.gasolinera(guardada.id).first()
        assertEquals("Estación A", leida?.nombre)
        assertEquals(listOf(guardada), repo.gasolineras().first())
    }

    @Test
    fun actualizarGasolineraConservaElId() = runTest {
        val original = nuevaEstacion()!!

        val ok = repo.actualizarGasolinera(
            id = original.id,
            nombre = "Nuevo nombre",
            direccion = "Calle 2",
            municipio = "Norte",
            distanciaDesvioIdaKm = 5.0,
            precioRegular = 23.50,
            activa = false
        )

        assertTrue(ok)
        val leida = repo.gasolinera(original.id).first()!!
        assertEquals("Nuevo nombre", leida.nombre)
        assertEquals("Norte", leida.municipio)
        assertFalse(leida.activa)
        assertEquals(1, repo.gasolineras().first().size)
    }

    @Test
    fun eliminarGasolineraInexistenteDevuelveFalse() = runTest {
        assertFalse(repo.eliminarGasolinera(999))
    }

    @Test
    fun eliminarGasolineraExistenteDevuelveTrue() = runTest {
        val e = nuevaEstacion()!!

        assertTrue(repo.eliminarGasolinera(e.id))
        assertNull(repo.gasolinera(e.id).first())
        assertTrue(repo.gasolineras().first().isEmpty())
    }

    // Cascada (RF-04, regla 6)

    @Test
    fun eliminarGasolineraBorraEnCascadaTodosSusRegistros() = runTest {
        val e = nuevaEstacion(premium = 25.4)!!
        val otra = nuevaEstacion(nombre = "Otra")!!
        repo.agregarEvaluacion(e.id, 4, 4, 4, fecha = fecha)
        repo.agregarReporteSaturacion(e.id, 3, 5, fecha)
        repo.agregarCargaCombustible(e.id, TipoCombustible.REGULAR, 10.0, 23.5, fecha)
        repo.agregarEvaluacion(otra.id, 5, 5, 5, fecha = fecha)

        repo.eliminarGasolinera(e.id)

        assertTrue(repo.evaluacionesDe(e.id).first().isEmpty())
        assertTrue(repo.reportesDe(e.id).first().isEmpty())
        assertTrue(repo.cargasDe(e.id).first().isEmpty())
        assertTrue(repo.registrosPrecioDe(e.id).first().isEmpty())
        assertEquals(1, repo.evaluaciones().first().size)
        assertEquals(1, repo.registrosPrecio().first().size)
    }

    // IDs

    @Test
    fun losIdsEliminadosNoSeReutilizan() = runTest {
        val primera = nuevaEstacion()!!
        val segunda = nuevaEstacion(nombre = "Segunda")!!
        repo.eliminarGasolinera(segunda.id)

        val tercera = nuevaEstacion(nombre = "Tercera")!!

        assertTrue(tercera.id > segunda.id)
        assertTrue(segunda.id > primera.id)
    }

    // Estación inexistente (regla 6)

    @Test
    fun rechazaRegistrosDeEstacionInexistente() = runTest {
        assertNull(repo.agregarEvaluacion(999, 4, 4, 4, fecha = fecha))
        assertNull(repo.agregarReporteSaturacion(999, 2, 3, fecha))
        assertNull(repo.agregarCargaCombustible(999, TipoCombustible.REGULAR, 10.0, 23.5, fecha))
        assertTrue(repo.evaluaciones().first().isEmpty())
        assertTrue(repo.reportes().first().isEmpty())
        assertTrue(repo.cargas().first().isEmpty())
    }

    @Test
    fun actualizarEstacionInexistenteDevuelveFalse() = runTest {
        val ok = repo.actualizarGasolinera(
            id = 999, nombre = "X", direccion = "Y", municipio = "Z",
            distanciaDesvioIdaKm = 1.0, precioRegular = 23.0
        )
        assertFalse(ok)
        assertTrue(repo.registrosPrecio().first().isEmpty())
    }

    // Validaciones

    @Test
    fun rechazaDatosInvalidos() = runTest {
        assertNull(nuevaEstacion(nombre = "  "))
        assertNull(nuevaEstacion(regular = null))
        assertNull(nuevaEstacion(regular = 0.0))
        assertNull(nuevaEstacion(regular = -1.0))
        assertNull(nuevaEstacion(regular = Double.NaN))
        assertNull(
            repo.agregarGasolinera("A", "B", "C", distanciaDesvioIdaKm = -1.0, precioRegular = 23.0)
        )
        assertTrue(repo.gasolineras().first().isEmpty())

        val e = nuevaEstacion()!!
        assertNull(repo.agregarEvaluacion(e.id, 0, 4, 4, fecha = fecha))
        assertNull(repo.agregarEvaluacion(e.id, 4, 6, 4, fecha = fecha))
        assertNull(repo.agregarReporteSaturacion(e.id, -1, 0, fecha))
        assertNull(repo.agregarCargaCombustible(e.id, TipoCombustible.REGULAR, 0.0, 23.5, fecha))
        assertNull(repo.agregarCargaCombustible(e.id, TipoCombustible.REGULAR, 10.0, -1.0, fecha))
        assertFalse(
            repo.actualizarGasolinera(
                e.id, "A", "B", "C", 1.0, precioRegular = null, precioPremium = null, precioDiesel = null
            )
        )
    }

    // Ida y vuelta de fechas, enums y precios nulos

    @Test
    fun conservaFechasEnumsYPreciosNulos() = runTest {
        val e = nuevaEstacion(regular = null, diesel = 24.3)!!
        val evaluacion = repo.agregarEvaluacion(e.id, 5, 4, 3, "Buen servicio", fecha)!!
        val carga = repo.agregarCargaCombustible(e.id, TipoCombustible.DIESEL, 12.5, 24.3, fecha)!!
        val reporte = repo.agregarReporteSaturacion(e.id, 7, 15, fecha)!!

        val leida = repo.gasolinera(e.id).first()!!
        assertNull(leida.precioRegular)
        assertNull(leida.precioPremium)
        assertEquals(24.3, leida.precioDiesel!!, 0.0)

        assertEquals(listOf(evaluacion), repo.evaluacionesDe(e.id).first())
        assertEquals(fecha, repo.evaluacionesDe(e.id).first().single().fecha)
        assertEquals(listOf(carga), repo.cargasDe(e.id).first())
        assertEquals(TipoCombustible.DIESEL, repo.cargasDe(e.id).first().single().tipoCombustible)
        assertEquals(listOf(reporte), repo.reportesDe(e.id).first())
        assertEquals(fecha, repo.reportesDe(e.id).first().single().fechaHora)
    }

    // Historial de precios automático

    @Test
    fun altaGeneraUnRegistroPorCadaPrecio() = runTest {
        val e = nuevaEstacion(regular = 23.5, premium = 25.4)!!

        val registros = repo.registrosPrecioDe(e.id).first()

        assertEquals(2, registros.size)
        assertEquals(
            setOf(TipoCombustible.REGULAR to 23.5, TipoCombustible.PREMIUM to 25.4),
            registros.map { it.tipoCombustible to it.precio }.toSet()
        )
        assertTrue(registros.all { it.fecha == fecha })
    }

    @Test
    fun edicionRegistraSoloLosPreciosModificados() = runTest {
        val e = nuevaEstacion(regular = 23.5, premium = 25.4)!!
        val despues = fecha.plusDays(1)

        repo.actualizarGasolinera(
            id = e.id, nombre = e.nombre, direccion = e.direccion, municipio = e.municipio,
            distanciaDesvioIdaKm = e.distanciaDesvioIdaKm,
            precioRegular = 23.2, precioPremium = 25.4, fecha = despues
        )

        val regulares = repo.registrosPrecioDe(e.id, TipoCombustible.REGULAR).first()
        assertEquals(listOf(23.5, 23.2), regulares.map { it.precio })
        assertEquals(despues, regulares.last().fecha)
        assertEquals(1, repo.registrosPrecioDe(e.id, TipoCombustible.PREMIUM).first().size)
        assertEquals(3, repo.registrosPrecioDe(e.id).first().size)
    }

    @Test
    fun edicionSinCambiosDePrecioNoGeneraRegistros() = runTest {
        val e = nuevaEstacion(regular = 23.5)!!

        repo.actualizarGasolinera(
            id = e.id, nombre = "Otro nombre", direccion = e.direccion, municipio = e.municipio,
            distanciaDesvioIdaKm = e.distanciaDesvioIdaKm, precioRegular = 23.5,
            fecha = fecha.plusDays(1)
        )

        assertEquals(1, repo.registrosPrecio().first().size)
    }

    // Favoritas y visitadas

    @Test
    fun marcarYDesmarcarFavorita() = runTest {
        val b = nuevaEstacion(nombre = "beta")!!
        val a = nuevaEstacion(nombre = "Alfa")!!
        nuevaEstacion(nombre = "Sin marca")

        assertTrue(repo.actualizarFavorita(b.id, true))
        assertTrue(repo.actualizarFavorita(a.id, true))
        assertEquals(listOf("Alfa", "beta"), repo.favoritas().first().map { it.nombre })

        repo.actualizarFavorita(a.id, false)
        assertEquals(listOf("beta"), repo.favoritas().first().map { it.nombre })
        assertFalse(repo.actualizarFavorita(999, true))
    }

    @Test
    fun registrarCargaMarcaVisitadaSinRetrocederLaFecha() = runTest {
        val primera = nuevaEstacion(nombre = "Primera")!!
        val segunda = nuevaEstacion(nombre = "Segunda")!!
        nuevaEstacion(nombre = "Sin visita")
        assertTrue(repo.visitadas().first().isEmpty())

        repo.agregarCargaCombustible(primera.id, TipoCombustible.REGULAR, 10.0, 23.5, fecha)
        repo.agregarCargaCombustible(segunda.id, TipoCombustible.REGULAR, 10.0, 23.5, fecha.plusDays(1))
        repo.agregarCargaCombustible(segunda.id, TipoCombustible.REGULAR, 10.0, 23.5, fecha.minusDays(5))

        val visitadas = repo.visitadas().first()
        assertEquals(listOf("Segunda", "Primera"), visitadas.map { it.nombre })
        assertEquals(fecha.plusDays(1), visitadas.first().fechaUltimaVisita)
        assertFalse(repo.marcarVisitada(999))
    }

    // Los flujos reaccionan a las escrituras

    @Test
    fun elFlujoEmiteDeNuevoTrasUnaEscritura() = runTest {
        assertTrue(repo.gasolineras().first().isEmpty())

        nuevaEstacion()

        assertEquals(1, repo.gasolineras().first().size)
    }
}
