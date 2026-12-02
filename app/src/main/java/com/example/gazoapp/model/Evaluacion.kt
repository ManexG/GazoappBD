package com.example.gazoapp.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDateTime

/**
 * Vinculada al ID estable de la gasolinera; se elimina en cascada con ella.
 */
@Entity(
    tableName = "evaluacion",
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
data class Evaluacion(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gasolineraId: Int,
    val atencion: Int,
    val limpieza: Int,
    val rapidez: Int,
    val comentario: String? = null,
    val fecha: LocalDateTime
) {
    val calificacion: Double
        get() = (atencion + limpieza + rapidez) / 3.0
}
