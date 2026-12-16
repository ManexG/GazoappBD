package com.example.gazoapp.data

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.gazoapp.data.local.GazoDatabase
import com.example.gazoapp.model.ResultadoInegi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigracionTest {

    private val instrumentacion = InstrumentationRegistry.getInstrumentation()
    private val contexto = instrumentacion.targetContext
    private val nombre = "migracion-test.db"

    @Before
    @After
    fun borrar() {
        contexto.deleteDatabase(nombre)
    }

    private fun crearVersion1(sql: SQLiteDatabase) {
        val esquema = JSONObject(
            instrumentacion.context.assets
                .open("com.example.gazoapp.data.local.GazoDatabase/1.json")
                .bufferedReader().use { it.readText() }
        ).getJSONObject("database")

        val entidades = esquema.getJSONArray("entities")
        for (i in 0 until entidades.length()) {
            val entidad = entidades.getJSONObject(i)
            val tabla = entidad.getString("tableName")
            sql.execSQL(entidad.getString("createSql").replace("${'$'}{TABLE_NAME}", tabla))
            val indices = entidad.optJSONArray("indices") ?: continue
            for (j in 0 until indices.length()) {
                val crear = indices.getJSONObject(j).getString("createSql")
                sql.execSQL(crear.replace("${'$'}{TABLE_NAME}", tabla))
            }
        }
        val preparacion = esquema.getJSONArray("setupQueries")
        for (i in 0 until preparacion.length()) sql.execSQL(preparacion.getString(i))
        sql.version = 1
    }

    @Test
    fun migrarDe1a2ConservaLosDatosYPermiteLasColumnasNuevas() = runTest {
        contexto.getDatabasePath(nombre).parentFile!!.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(contexto.getDatabasePath(nombre), null).use { sql ->
            crearVersion1(sql)
            sql.execSQL(
                "INSERT INTO gasolinera (id, nombre, marca, direccion, municipio, precioRegular, " +
                    "distanciaDesvioIdaKm, activa) VALUES (1, 'Vieja', '', 'Calle 1', 'Centro', 23.5, 2.0, 1)"
            )
        }

        val db = GazoDatabase.crear(contexto, nombre)
        try {
            val repo = RepositorioGazoRoom(db)

            val vieja = repo.gasolineras().first().single()
            assertEquals("Vieja", vieja.nombre)
            assertEquals(23.5, vieja.precioRegular!!, 0.0)
            assertNull(vieja.idInegi)
            assertFalse(vieja.esFavorita)
            assertFalse(vieja.visitada)

            val resultado = ResultadoInegi("123", "INEGI", "Calle 2", "Norte", 19.4, -99.1)
            val id = repo.obtenerOCrearDesdeInegi(resultado)
            assertEquals(id, repo.obtenerOCrearDesdeInegi(resultado))
            assertEquals(2, repo.gasolineras().first().size)

            assertTrue(repo.actualizarFavorita(id, true))
            assertTrue(repo.marcarVisitada(id))
            val nueva = repo.gasolinera(id).first()!!
            assertTrue(nueva.esFavorita && nueva.visitada && nueva.fechaUltimaVisita != null)
            assertFalse(repo.actualizarFavorita(999, true))
        } finally {
            db.close()
        }
    }
}
