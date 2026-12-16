package com.example.gazoapp.logic

import com.example.gazoapp.model.Ubicacion

const val ENTRADA_ESTACION_M = 50.0
const val SALIDA_ESTACION_M = 80.0
const val PERMANENCIA_MIN_MS = 3 * 60_000L
const val PERMANENCIA_MAX_MS = 20 * 60_000L

/**
 * Estima una carga de gasolina por la permanencia junto a una estación (Fase 16).
 * Es una suposición: quien la use debe preguntar al usuario antes de registrar nada.
 */
class DeteccionCarga {
    data class CargaProbable(val estacionId: Int, val entradaMs: Long, val salidaMs: Long)

    private var estacionId: Int? = null
    private var entradaMs = 0L

    /** Devuelve la carga probable al salir de una estación tras una permanencia de 3 a 20 min. */
    fun procesar(lectura: Ubicacion, ahoraMs: Long, estaciones: Map<Int, Ubicacion>): CargaProbable? {
        if (!lecturaPrecisa(lectura)) return null

        val actual = estacionId
        if (actual == null) {
            val cercana = estaciones.minByOrNull { distanciaMetros(lectura, it.value) } ?: return null
            if (distanciaMetros(lectura, cercana.value) <= ENTRADA_ESTACION_M) {
                estacionId = cercana.key
                entradaMs = ahoraMs
            }
            return null
        }

        // Entre 50 y 80 m se sigue "dentro": el margen evita entradas/salidas falsas por ruido del GPS.
        val posicion = estaciones[actual]
        if (posicion != null && distanciaMetros(lectura, posicion) <= SALIDA_ESTACION_M) return null

        estacionId = null
        val permanencia = ahoraMs - entradaMs
        return if (posicion != null && permanencia in PERMANENCIA_MIN_MS..PERMANENCIA_MAX_MS)
            CargaProbable(actual, entradaMs, ahoraMs)
        else null
    }
}
