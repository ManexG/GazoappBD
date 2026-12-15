package com.example.gazoapp.model

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDateTime

/**
 * `distanciaDesvioIdaKm` es una referencia declarada por quien registra la estación,
 * no una distancia geográfica calculada (regla de negocio: sin GPS en esta etapa).
 */
@Entity(tableName = "gasolinera", indices = [Index(value = ["idInegi"], unique = true)])
data class Gasolinera(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val marca: String = "",
    val direccion: String,
    val municipio: String,
    val precioRegular: Double? = null,
    val precioPremium: Double? = null,
    val precioDiesel: Double? = null,
    val distanciaDesvioIdaKm: Double,
    val activa: Boolean = true,
    val idInegi: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null,
    @ColumnInfo(defaultValue = "0") val esFavorita: Boolean = false,
    @ColumnInfo(defaultValue = "0") val visitada: Boolean = false,
    val fechaUltimaVisita: LocalDateTime? = null
) {
    fun precioPorTipo(tipo: TipoCombustible): Double? = when (tipo) {
        TipoCombustible.REGULAR -> precioRegular
        TipoCombustible.PREMIUM -> precioPremium
        TipoCombustible.DIESEL -> precioDiesel
    }
}
