package com.example.gazoapp.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gazoapp.data.local.GazoDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Usa el archivo real de la app: arranque vacío y persistencia entre aperturas. */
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
    fun laBaseNuevaArrancaVacia() = runTest {
        assertTrue(abrir().gasolineras().first().isEmpty())
    }

    @Test
    fun losDatosSobrevivenAlReabrir() = runTest {
        var repo = abrir()
        val nueva = repo.agregarGasolinera("Mía", "Calle 1", "Centro", 1.0, precioRegular = 23.0)!!
        cerrar()

        repo = abrir()

        assertEquals(listOf(nueva), repo.gasolineras().first())
    }
}
