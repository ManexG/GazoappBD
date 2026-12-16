package com.example.gazoapp.data.remote

import com.example.gazoapp.model.Ruta
import com.example.gazoapp.model.Ubicacion
import com.google.gson.JsonParser
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import java.io.IOException

/** Rutas en auto con OpenRouteService. */
class ClienteOrs(
    private val token: String,
    urlBase: String = "https://api.heigit.org/openrouteservice/"
) {
    private interface Api {
        @POST("v2/directions/driving-car/geojson")
        suspend fun rutas(
            @Header("Authorization") token: String,
            @Body peticion: PeticionOrs
        ): RespuestaOrs
    }

    private val api = Retrofit.Builder()
        .baseUrl(urlBase)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(Api::class.java)

    /**
     * Devuelve al menos una ruta. Con [alternativas] pide hasta 3 (ORS solo lo
     * permite hasta 100 km). Lanza excepción con un mensaje para el usuario.
     */
    suspend fun trazar(origen: Ubicacion, destino: Ubicacion, alternativas: Boolean = false): List<Ruta> {
        require(valida(origen) && valida(destino)) { "Coordenadas no válidas." }
        check(token.isNotBlank()) { "Falta ors.token en local.properties." }

        val peticion = PeticionOrs(
            coordinates = listOf(origen, destino).map { listOf(it.longitud, it.latitud) },
            alternativas = if (alternativas) AlternativasOrs(3) else null
        )
        val respuesta = try {
            api.rutas(token, peticion)
        } catch (e: HttpException) {
            throw IOException(mensajeDe(e))
        } catch (e: IOException) {
            throw IOException("Sin conexión con el servicio de rutas. Revisa tu internet.")
        }

        return respuesta.aRutas().ifEmpty { throw IOException("No se encontró una ruta.") }
    }

    private fun valida(u: Ubicacion) = u.latitud in -90.0..90.0 && u.longitud in -180.0..180.0

    private fun mensajeDe(e: HttpException): String {
        // El cuerpo trae "error": {"code", "message"} o solo un texto.
        val codigo = runCatching {
            JsonParser.parseString(e.response()?.errorBody()?.string())
                .asJsonObject.getAsJsonObject("error").get("code").asInt
        }.getOrNull()

        return when {
            codigo == 2004 -> "El trayecto es demasiado largo para esta consulta."
            codigo == 2009 -> "No hay ruta entre esos dos puntos."
            codigo == 2010 -> "No hay una calle cerca del origen o del destino (fuera de cobertura)."
            e.code() == 401 -> "La clave de rutas no es válida."
            e.code() == 403 -> "La clave de rutas no es válida o agotó su cuota diaria."
            e.code() == 429 -> "Demasiadas consultas de rutas. Intenta en un minuto."
            else -> "El servicio de rutas respondió con error ${e.code()}."
        }
    }
}
