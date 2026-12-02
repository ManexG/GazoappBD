package com.example.gazoapp.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import com.example.gazoapp.model.Evaluacion
import kotlinx.coroutines.flow.Flow

@Dao
interface EvaluacionDao {

    @Query("SELECT * FROM evaluacion ORDER BY fecha, id")
    fun observarTodas(): Flow<List<Evaluacion>>

    @Query("SELECT * FROM evaluacion WHERE gasolineraId = :gasolineraId ORDER BY fecha, id")
    fun observarDe(gasolineraId: Int): Flow<List<Evaluacion>>

    @Insert
    suspend fun insertar(evaluacion: Evaluacion): Long
}
