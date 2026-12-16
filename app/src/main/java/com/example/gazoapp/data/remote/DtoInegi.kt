package com.example.gazoapp.data.remote

import com.example.gazoapp.model.ResultadoInegi
import com.google.gson.annotations.SerializedName

/** Campos del DENUE que usa la app. Todos anulables: Gson no respeta la nulabilidad de Kotlin. */
data class DtoInegi(
    @SerializedName("Id") val id: String? = null,
    @SerializedName("Nombre") val nombre: String? = null,
    @SerializedName("Tipo_vialidad") val tipoVialidad: String? = null,
    @SerializedName("Calle") val calle: String? = null,
    @SerializedName("Num_Exterior") val numero: String? = null,
    @SerializedName("Colonia") val colonia: String? = null,
    @SerializedName("CP") val cp: String? = null,
    /** "LOCALIDAD,Municipio,ENTIDAD" */
    @SerializedName("Ubicacion") val ubicacion: String? = null,
    @SerializedName("Latitud") val latitud: String? = null,
    @SerializedName("Longitud") val longitud: String? = null,
    @SerializedName("Clase_actividad") val claseActividad: String? = null
) {
    /** `null` si no trae id o nombre: sin ellos no se puede guardar. */
    fun aResultado(): ResultadoInegi? {
        if (id.isNullOrBlank() || nombre.isNullOrBlank()) return null

        val via = listOf(tipoVialidad, calle, numero)
            .mapNotNull { it?.trim()?.ifEmpty { null } }
            .joinToString(" ")
        val direccion = listOf(
            via,
            colonia?.trim().orEmpty(),
            cp?.trim()?.ifEmpty { null }?.let { "CP $it" }.orEmpty()
        ).filter { it.isNotEmpty() }.joinToString(", ")

        return ResultadoInegi(
            idInegi = id,
            nombre = nombre.trim(),
            direccion = direccion.ifEmpty { "Sin dirección" },
            municipio = ubicacion?.split(",")?.getOrNull(1)?.trim()?.ifEmpty { null }
                ?: "Sin municipio",
            latitud = latitud?.toDoubleOrNull(),
            longitud = longitud?.toDoubleOrNull()
        )
    }
}
