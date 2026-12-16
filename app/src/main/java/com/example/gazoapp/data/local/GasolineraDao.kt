package com.example.gazoapp.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import androidx.room3.Update
import com.example.gazoapp.model.Gasolinera
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

@Dao
interface GasolineraDao {

    @Query("SELECT * FROM gasolinera ORDER BY id")
    fun observarTodas(): Flow<List<Gasolinera>>

    @Query("SELECT * FROM gasolinera WHERE esFavorita = 1 ORDER BY nombre COLLATE NOCASE, id")
    fun observarFavoritas(): Flow<List<Gasolinera>>

    @Query("SELECT * FROM gasolinera WHERE visitada = 1 ORDER BY fechaUltimaVisita DESC, id")
    fun observarVisitadas(): Flow<List<Gasolinera>>

    @Query("SELECT * FROM gasolinera WHERE id = :id")
    fun observar(id: Int): Flow<Gasolinera?>

    @Query("SELECT * FROM gasolinera WHERE id = :id")
    suspend fun buscar(id: Int): Gasolinera?

    @Query("SELECT * FROM gasolinera WHERE idInegi = :idInegi")
    suspend fun buscarPorIdInegi(idInegi: String): Gasolinera?

    @Query("UPDATE gasolinera SET esFavorita = :esFavorita WHERE id = :id")
    suspend fun actualizarFavorita(id: Int, esFavorita: Boolean): Int

    // MAX: registrar una carga atrasada no debe retroceder la última visita.
    @Query(
        "UPDATE gasolinera SET visitada = 1, " +
            "fechaUltimaVisita = MAX(COALESCE(fechaUltimaVisita, :fechaHora), :fechaHora) WHERE id = :id"
    )
    suspend fun marcarVisitada(id: Int, fechaHora: LocalDateTime): Int

    @Insert
    suspend fun insertar(gasolinera: Gasolinera): Long

    @Update
    suspend fun actualizar(gasolinera: Gasolinera)

    @Query("DELETE FROM gasolinera WHERE id = :id")
    suspend fun eliminar(id: Int): Int
}
