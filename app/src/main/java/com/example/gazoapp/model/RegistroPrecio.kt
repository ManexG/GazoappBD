package com.example.gazoapp.model

import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.time.LocalDateTime

/**
 * Mejora de innovación "Historial de precios": fotografía del precio de un
 * combustible en una estación en un momento dado, para construir tendencias
 * locales (sube/baja) sin depender de fuentes externas.
 */
@Entity(
    tableName = "registro_precio",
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
data class RegistroPrecio(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gasolineraId: Int,
    val tipoCombustible: TipoCombustible,
    val precio: Double,
    val fecha: LocalDateTime
)
