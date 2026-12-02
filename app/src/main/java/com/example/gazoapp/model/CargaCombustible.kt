package com.example.gazoapp.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDateTime

/**
 * Mejora de innovación "Mis cargas": abastecimiento ficticio registrado por el
 * usuario para una estación, con fines de seguimiento personal de gasto.
 */
@Entity(
    tableName = "carga_combustible",
    foreignKeys = [
        ForeignKey(
            entity = Gasolinera::class,
            parentColumns = ["id"],
            childColumns = ["gasolineraId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("gasolineraId")]
)
data class CargaCombustible(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gasolineraId: Int,
    val tipoCombustible: TipoCombustible,
    val litros: Double,
    val precioPorLitro: Double,
    val fecha: LocalDateTime
) {
    val costoTotal: Double
        get() = litros * precioPorLitro
}
