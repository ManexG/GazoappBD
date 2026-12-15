package com.example.gazoapp.model

/** [precisionMetros] solo viene en lecturas de GPS (Fase 13). */
data class Ubicacion(
    val latitud: Double,
    val longitud: Double,
    val precisionMetros: Float? = null
)
