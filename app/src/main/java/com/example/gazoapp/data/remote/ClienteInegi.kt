package com.example.gazoapp.data.remote

import com.example.gazoapp.model.ResultadoInegi
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.stream.MalformedJsonException
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.io.IOException

/** Consulta del DENUE: gasolineras (SCIAN 468411) de una entidad. */
class ClienteInegi(
    private val token: String,
    urlBase: String = "https://www.inegi.org.mx/app/api/denue/v1/consulta/"
) {
    // shortcut: un solo bloque de 5000 registros sin paginar; paginar si una entidad llega a ese número.
    // Parámetros: entidad, 7 niveles geográficos/sector sin filtrar, clase, nombre, inicial, final, id, token.
    private interface Api {
        @GET("BuscarAreaAct/{entidad}/0/0/0/0/0/0/0/468411/0/1/5000/0/{token}")
        suspend fun buscar(@Path("entidad") entidad: String, @Path("token") token: String): JsonElement

        @GET("Buscar/gasolina/{lat},{lon}/{metros}/{token}")
        suspend fun cercanas(
            @Path("lat") lat: Double,
            @Path("lon") lon: Double,
            @Path("metros") metros: Int,
            @Path("token") token: String
        ): JsonElement
    }

    // Sin interceptor de bitácora: la URL lleva el token.
    private val api = Retrofit.Builder()
        .baseUrl(urlBase)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(Api::class.java)

    /** Lanza excepción con un mensaje apto para mostrar al usuario. */
    suspend fun buscar(entidad: String): List<ResultadoInegi> {
        require(entidad.matches(Regex("0[1-9]|[12][0-9]|3[0-2]"))) { "Entidad no válida." }
        return consultar { api.buscar(entidad, token) }
    }

    /** Gasolineras a menos de [metros] (máx. 5000 en el DENUE) de un punto. */
    suspend fun cercanas(lat: Double, lon: Double, metros: Int): List<ResultadoInegi> {
        require(lat in -90.0..90.0 && lon in -180.0..180.0 && metros in 1..5000) { "Búsqueda no válida." }
        // "gasolina" trae todas las del SCIAN 468411 en las pruebas, pero también algún negocio ajeno: se filtra por clase.
        return consultar(soloGasolina = true) { api.cercanas(lat, lon, metros, token) }
    }

    private suspend fun consultar(soloGasolina: Boolean = false, llamada: suspend () -> JsonElement): List<ResultadoInegi> {
        check(token.isNotBlank()) { "Falta inegi.token en local.properties." }

        val respuesta = try {
            llamada()
        } catch (e: HttpException) {
            throw IOException(
                if (e.code() == 429) "Se agotó la cuota de consultas a INEGI."
                else "INEGI respondió con error ${e.code()}."
            )
        } catch (e: MalformedJsonException) {
            throw IOException("Respuesta inesperada de INEGI.")
        } catch (e: IOException) {
            throw IOException("Sin conexión con INEGI. Revisa tu internet.")
        }

        // INEGI contesta 200 con un texto cuando no hay datos o el token no sirve.
        if (!respuesta.isJsonArray) {
            val texto = if (respuesta.isJsonPrimitive) respuesta.asString.trim() else ""
            if (texto.startsWith("No hay resultados")) return emptyList()
            throw IOException(texto.ifEmpty { "Respuesta inesperada de INEGI." })
        }

        val gson = Gson()
        return respuesta.asJsonArray.mapNotNull {
            val dto = gson.fromJson(it, DtoInegi::class.java)
            if (soloGasolina && dto.claseActividad?.contains("gasolina", ignoreCase = true) != true) null
            else dto.aResultado()
        }
    }
}
