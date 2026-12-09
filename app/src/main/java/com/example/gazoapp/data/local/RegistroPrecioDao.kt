package com.example.gazoapp.data.local

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.Query
import com.example.gazoapp.model.RegistroPrecio
import com.example.gazoapp.model.TipoCombustible
import kotlinx.coroutines.flow.Flow

@Dao
interface RegistroPrecioDao {

    @Query("SELECT * FROM registro_precio ORDER BY fecha, id")
    fun observarTodos(): Flow<List<RegistroPrecio>>

    @Query("SELECT * FROM registro_precio WHERE gasolineraId = :gasolineraId ORDER BY fecha, id")
    fun observarDe(gasolineraId: Int): Flow<List<RegistroPrecio>>

    @Query(
        "SELECT * FROM registro_precio " +
            "WHERE gasolineraId = :gasolineraId AND tipoCombustible = :tipo ORDER BY fecha, id"
    )
    fun observarDe(gasolineraId: Int, tipo: TipoCombustible): Flow<List<RegistroPrecio>>

    @Insert
    suspend fun insertar(registro: RegistroPrecio): Long
}
