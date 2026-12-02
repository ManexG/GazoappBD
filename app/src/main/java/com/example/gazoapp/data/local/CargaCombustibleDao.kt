package com.example.gazoapp.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import com.example.gazoapp.model.CargaCombustible
import kotlinx.coroutines.flow.Flow

@Dao
interface CargaCombustibleDao {

    @Query("SELECT * FROM carga_combustible ORDER BY fecha, id")
    fun observarTodas(): Flow<List<CargaCombustible>>

    @Query("SELECT * FROM carga_combustible WHERE gasolineraId = :gasolineraId ORDER BY fecha, id")
    fun observarDe(gasolineraId: Int): Flow<List<CargaCombustible>>

    @Insert
    suspend fun insertar(carga: CargaCombustible): Long
}
