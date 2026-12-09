package com.example.gazoapp.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import com.example.gazoapp.model.ReporteSaturacion
import kotlinx.coroutines.flow.Flow

@Dao
interface ReporteSaturacionDao {

    @Query("SELECT * FROM reporte_saturacion ORDER BY fechaHora, id")
    fun observarTodos(): Flow<List<ReporteSaturacion>>

    @Query("SELECT * FROM reporte_saturacion WHERE gasolineraId = :gasolineraId ORDER BY fechaHora, id")
    fun observarDe(gasolineraId: Int): Flow<List<ReporteSaturacion>>

    @Insert
    suspend fun insertar(reporte: ReporteSaturacion): Long
}
