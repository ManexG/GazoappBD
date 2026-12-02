package com.example.gazoapp.model

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/**
 * `distanciaDesvioIdaKm` es una referencia declarada por quien registra la estación,
 * no una distancia geográfica calculada (regla de negocio: sin GPS en esta etapa).
 */
@Entity(tableName = "gasolinera")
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
    val activa: Boolean = true
) {
    fun precioPorTipo(tipo: TipoCombustible): Double? = when (tipo) {
        TipoCombustible.REGULAR -> precioRegular
        TipoCombustible.PREMIUM -> precioPremium
        TipoCombustible.DIESEL -> precioDiesel
    }
}
