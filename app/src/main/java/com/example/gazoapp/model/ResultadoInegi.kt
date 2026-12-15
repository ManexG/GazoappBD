package com.example.gazoapp.model

/** Estación devuelta por una búsqueda en INEGI, todavía sin guardar en Room. */
data class ResultadoInegi(
    val idInegi: String,
    val nombre: String,
    val direccion: String,
    val municipio: String,
    val latitud: Double?,
    val longitud: Double?
)
