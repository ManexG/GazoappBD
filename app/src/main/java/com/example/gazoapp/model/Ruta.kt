package com.example.gazoapp.model

/** Trayecto en auto calculado por OpenRouteService; [puntos] es la polilínea. */
data class Ruta(
    val distanciaKm: Double,
    val duracionMinutos: Double,
    val puntos: List<Ubicacion>
)
