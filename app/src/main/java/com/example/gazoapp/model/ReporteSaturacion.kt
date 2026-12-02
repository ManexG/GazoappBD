package com.example.gazoapp.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDateTime

/**
 * Reporte manual, no una medición en vivo: la antigüedad de `fechaHora` debe
 * mostrarse siempre junto al nivel para no sugerir un estado "actual".
 */
@Entity(
    tableName = "reporte_saturacion",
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
data class ReporteSaturacion(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gasolineraId: Int,
    val vehiculosEnEspera: Int,
    val esperaMinutos: Int,
    val fechaHora: LocalDateTime
) {
    val nivel: NivelSaturacion
        get() = NivelSaturacion.desdeVehiculosEnEspera(vehiculosEnEspera)
}
