package com.example.gazoapp.data.remote

import com.example.gazoapp.model.Ruta
import com.example.gazoapp.model.Ubicacion
import com.google.gson.annotations.SerializedName

/** ORS usa el orden [longitud, latitud]. */
data class PeticionOrs(
    val coordinates: List<List<Double>>,
    @SerializedName("alternative_routes") val alternativas: AlternativasOrs? = null
)

data class AlternativasOrs(@SerializedName("target_count") val cantidad: Int)

/** Respuesta GeoJSON. Campos anulables: Gson no respeta la nulabilidad de Kotlin. */
data class RespuestaOrs(val features: List<TramoOrs>? = null) {
    data class TramoOrs(val geometry: Geometria? = null, val properties: Propiedades? = null)
    data class Geometria(val coordinates: List<List<Double>>? = null)
    data class Propiedades(val summary: Resumen? = null)

    /** Metros y segundos; ORS los omite cuando valen cero. */
    data class Resumen(val distance: Double? = null, val duration: Double? = null)

    fun aRutas(): List<Ruta> = features.orEmpty().mapNotNull { tramo ->
        val puntos = tramo.geometry?.coordinates.orEmpty()
            .filter { it.size >= 2 }
            .map { Ubicacion(latitud = it[1], longitud = it[0]) }
        val resumen = tramo.properties?.summary
        if (puntos.size < 2 || resumen == null) return@mapNotNull null
        Ruta(
            distanciaKm = (resumen.distance ?: 0.0) / 1000,
            duracionMinutos = (resumen.duration ?: 0.0) / 60,
            puntos = puntos
        )
    }
}
