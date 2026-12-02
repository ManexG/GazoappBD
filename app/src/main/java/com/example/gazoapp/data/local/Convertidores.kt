package com.example.gazoapp.data.local

import androidx.room3.ColumnTypeConverter
import java.time.LocalDateTime
import java.time.ZoneOffset

object Convertidores {

    @ColumnTypeConverter
    fun fechaALong(fecha: LocalDateTime): Long =
        fecha.toInstant(ZoneOffset.UTC).toEpochMilli()

    @ColumnTypeConverter
    fun longAFecha(milisegundos: Long): LocalDateTime =
        LocalDateTime.ofEpochSecond(
            Math.floorDiv(milisegundos, 1000L),
            (Math.floorMod(milisegundos, 1000L) * 1_000_000L).toInt(),
            ZoneOffset.UTC
        )
}
