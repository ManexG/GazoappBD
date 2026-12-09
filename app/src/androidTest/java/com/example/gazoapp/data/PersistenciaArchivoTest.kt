package com.example.gazoapp.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gazoapp.data.local.GazoDatabase
import com.example.gazoapp.model.TipoCombustible
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Usa el archivo real de la app: siembra única y persistencia entre aperturas. */
@RunWith(AndroidJUnit4::class)
class PersistenciaArchivoTest {

    private lateinit var contexto: Context
    private var db: GazoDatabase? = null

    @Before
    fun borrarArchivo() {
        contexto = InstrumentationRegistry.getInstrumentation().targetContext
        contexto.deleteDatabase(GazoDatabase.NOMBRE)
    }

    @After
    fun limpiar() {
        db?.close()
        contexto.deleteDatabase(GazoDatabase.NOMBRE)
    }

    private fun abrir(): RepositorioGazo {
        db = GazoDatabase.crear(contexto)
        return RepositorioGazoRoom(db!!)
    }

    private fun cerrar() {
        db?.close()
        db = null
    }

    @Test
    fun alCrearseLaBaseSeSiembranLosDatosDePrueba() = runTest {
        val repo = abrir()

        val estaciones = repo.gasolineras().first()

        assertEquals(9, estaciones.size)
        assertEquals(1, estaciones.count { !it.activa })
        assertEquals(2, estaciones.count { it.precioRegular == 23.20 })
        val a = estaciones.first { it.nombre == "Estación A" }
        assertEquals(
            listOf(23.50, 23.20),
            repo.registrosPrecioDe(a.id, TipoCombustible.REGULAR).first().map { it.precio }
        )
        assertEquals(8, repo.evaluaciones().first().size)
        assertEquals(4, repo.reportes().first().size)
        assertEquals(4, repo.cargas().first().size)
        assertTrue(
            repo.evaluacionesDe(estaciones.first { it.nombre == "Estación F" }.id).first().isEmpty()
        )
    }

    @Test
    fun losDatosSobreviven_yLaSiembraNoReapareceAlReabrir() = runTest {
        var repo = abrir()
        repo.gasolineras().first().forEach { repo.eliminarGasolinera(it.id) }
        assertTrue(repo.gasolineras().first().isEmpty())
        val nueva = repo.agregarGasolinera("Mía", "Calle 1", "Centro", 1.0, precioRegular = 23.0)!!
        cerrar()

        repo = abrir()

        assertEquals(listOf(nueva), repo.gasolineras().first())
        assertTrue(nueva.id > 9)
    }
}
