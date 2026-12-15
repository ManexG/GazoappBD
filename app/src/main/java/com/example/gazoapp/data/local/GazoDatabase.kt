package com.example.gazoapp.data.local

import android.content.Context
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import com.example.gazoapp.data.DatosPrueba
import com.example.gazoapp.model.CargaCombustible
import com.example.gazoapp.model.Evaluacion
import com.example.gazoapp.model.Gasolinera
import com.example.gazoapp.model.RegistroPrecio
import com.example.gazoapp.model.ReporteSaturacion
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [
        Gasolinera::class,
        Evaluacion::class,
        ReporteSaturacion::class,
        CargaCombustible::class,
        RegistroPrecio::class
    ],
    version = 2,
    exportSchema = true
)
@ColumnTypeConverters(Convertidores::class)
abstract class GazoDatabase : RoomDatabase() {

    abstract fun gasolineraDao(): GasolineraDao
    abstract fun evaluacionDao(): EvaluacionDao
    abstract fun reporteSaturacionDao(): ReporteSaturacionDao
    abstract fun cargaCombustibleDao(): CargaCombustibleDao
    abstract fun registroPrecioDao(): RegistroPrecioDao

    companion object {

        const val NOMBRE = "gazosmart.db"

        /** Solo agrega columnas: los datos de la versión 1 se conservan. */
        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override suspend fun migrate(connection: SQLiteConnection) {
                listOf(
                    "idInegi TEXT",
                    "latitud REAL",
                    "longitud REAL",
                    "esFavorita INTEGER NOT NULL DEFAULT 0",
                    "visitada INTEGER NOT NULL DEFAULT 0",
                    "fechaUltimaVisita INTEGER"
                ).forEach { connection.execSQL("ALTER TABLE gasolinera ADD COLUMN $it") }
                connection.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_gasolinera_idInegi ON gasolinera (idInegi)"
                )
            }
        }

        /** Base de datos de la app: archivo en disco, con datos de prueba sembrados al crearse. */
        fun crear(contexto: Context, nombre: String = NOMBRE): GazoDatabase =
            Room.databaseBuilder(contexto.applicationContext, GazoDatabase::class.java, nombre)
                .addMigrations(MIGRACION_1_2)
                .setDriver(AndroidSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .addCallback(object : Callback() {
                    override suspend fun onCreate(connection: SQLiteConnection) {
                        DatosPrueba.sembrar(connection)
                    }
                })
                .build()
    }
}
