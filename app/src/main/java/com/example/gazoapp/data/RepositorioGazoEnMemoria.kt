
package com.example.gazoapp.data

import com.example.gazoapp.model.CargaCombustible
import com.example.gazoapp.model.Evaluacion
import com.example.gazoapp.model.Gasolinera
import com.example.gazoapp.model.RegistroPrecio
import com.example.gazoapp.model.ReporteSaturacion
import com.example.gazoapp.model.TipoCombustible
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDateTime

class RepositorioGazoEnMemoria : RepositorioGazo {

    private val listaGasolineras = MutableStateFlow<List<Gasolinera>>(emptyList())
    private val listaEvaluaciones = MutableStateFlow<List<Evaluacion>>(emptyList())
    private val listaReportes = MutableStateFlow<List<ReporteSaturacion>>(emptyList())
    private val listaCargas = MutableStateFlow<List<CargaCombustible>>(emptyList())
    private val listaPrecios = MutableStateFlow<List<RegistroPrecio>>(emptyList())

    private var siguienteIdGasolinera = 1
    private var siguienteIdEvaluacion = 1
    private var siguienteIdReporte = 1
    private var siguienteIdCarga = 1
    private var siguienteIdPrecio = 1

    // GASOLINERAS

    override fun gasolineras(): Flow<List<Gasolinera>> =
        listaGasolineras

    override fun gasolinera(id: Int): Flow<Gasolinera?> =
        listaGasolineras.map { lista ->
            lista.find { it.id == id }
        }

    override suspend fun agregarGasolinera(
        nombre: String,
        direccion: String,
        municipio: String,
        distanciaDesvioIdaKm: Double,
        marca: String,
        precioRegular: Double?,
        precioPremium: Double?,
        precioDiesel: Double?,
        activa: Boolean,
        fecha: LocalDateTime
    ): Gasolinera? {

        if (nombre.isBlank() || direccion.isBlank() ||
            municipio.isBlank() || distanciaDesvioIdaKm < 0
        ) return null

        val precios = listOf(precioRegular, precioPremium, precioDiesel)
        if (precios.any { it != null && it <= 0 }) return null

        val nueva = Gasolinera(
            id = siguienteIdGasolinera++,
            nombre = nombre,
            marca = marca,
            direccion = direccion,
            municipio = municipio,
            distanciaDesvioIdaKm = distanciaDesvioIdaKm,
            precioRegular = precioRegular,
            precioPremium = precioPremium,
            precioDiesel = precioDiesel,
            activa = activa
        )

        listaGasolineras.value = listaGasolineras.value + nueva
        registrarPrecios(nueva, fecha)

        return nueva
    }

    override suspend fun actualizarGasolinera(
        id: Int,
        nombre: String,
        direccion: String,
        municipio: String,
        distanciaDesvioIdaKm: Double,
        marca: String,
        precioRegular: Double?,
        precioPremium: Double?,
        precioDiesel: Double?,
        activa: Boolean,
        fecha: LocalDateTime
    ): Boolean {

        val anterior = listaGasolineras.value.find { it.id == id }
            ?: return false

        if (nombre.isBlank() || direccion.isBlank() ||
            municipio.isBlank() || distanciaDesvioIdaKm < 0
        ) return false

        val precios = listOf(precioRegular, precioPremium, precioDiesel)
        if (precios.any { it != null && it <= 0 }) return false

        val actualizada = anterior.copy(
            nombre = nombre,
            marca = marca,
            direccion = direccion,
            municipio = municipio,
            distanciaDesvioIdaKm = distanciaDesvioIdaKm,
            precioRegular = precioRegular,
            precioPremium = precioPremium,
            precioDiesel = precioDiesel,
            activa = activa
        )

        listaGasolineras.value = listaGasolineras.value.map {
            if (it.id == id) actualizada else it
        }

        registrarPrecios(actualizada, fecha)
        return true
    }

    override suspend fun eliminarGasolinera(id: Int): Boolean {
        if (listaGasolineras.value.none { it.id == id }) return false

        listaGasolineras.value =
            listaGasolineras.value.filterNot { it.id == id }

        listaEvaluaciones.value =
            listaEvaluaciones.value.filterNot { it.gasolineraId == id }

        listaReportes.value =
            listaReportes.value.filterNot { it.gasolineraId == id }

        listaCargas.value =
            listaCargas.value.filterNot { it.gasolineraId == id }

        listaPrecios.value =
            listaPrecios.value.filterNot { it.gasolineraId == id }

        return true
    }

    // EVALUACIONES

    override fun evaluaciones(): Flow<List<Evaluacion>> =
        listaEvaluaciones

    override fun evaluacionesDe(gasolineraId: Int): Flow<List<Evaluacion>> =
        listaEvaluaciones.map { lista ->
            lista.filter { it.gasolineraId == gasolineraId }
        }

    override suspend fun agregarEvaluacion(
        gasolineraId: Int,
        atencion: Int,
        limpieza: Int,
        rapidez: Int,
        comentario: String?,
        fecha: LocalDateTime
    ): Evaluacion? {

        if (listaGasolineras.value.none { it.id == gasolineraId }) return null
        if (atencion !in 1..5 || limpieza !in 1..5 || rapidez !in 1..5) return null

        val nueva = Evaluacion(
            id = siguienteIdEvaluacion++,
            gasolineraId = gasolineraId,
            atencion = atencion,
            limpieza = limpieza,
            rapidez = rapidez,
            comentario = comentario,
            fecha = fecha
        )

        listaEvaluaciones.value = listaEvaluaciones.value + nueva
        return nueva
    }

    // REPORTES DE SATURACION

    override fun reportes(): Flow<List<ReporteSaturacion>> =
        listaReportes

    override fun reportesDe(gasolineraId: Int): Flow<List<ReporteSaturacion>> =
        listaReportes.map { lista ->
            lista.filter { it.gasolineraId == gasolineraId }
        }

    override suspend fun agregarReporteSaturacion(
        gasolineraId: Int,
        vehiculosEnEspera: Int,
        esperaMinutos: Int,
        fechaHora: LocalDateTime
    ): ReporteSaturacion? {

        if (listaGasolineras.value.none { it.id == gasolineraId }) return null
        if (vehiculosEnEspera < 0 || esperaMinutos < 0) return null

        val nuevo = ReporteSaturacion(
            id = siguienteIdReporte++,
            gasolineraId = gasolineraId,
            vehiculosEnEspera = vehiculosEnEspera,
            esperaMinutos = esperaMinutos,
            fechaHora = fechaHora
        )

        listaReportes.value = listaReportes.value + nuevo
        return nuevo
    }

    // MIS CARGAS

    override fun cargas(): Flow<List<CargaCombustible>> =
        listaCargas

    override fun cargasDe(gasolineraId: Int): Flow<List<CargaCombustible>> =
        listaCargas.map { lista ->
            lista.filter { it.gasolineraId == gasolineraId }
        }

    override suspend fun agregarCargaCombustible(
        gasolineraId: Int,
        tipoCombustible: TipoCombustible,
        litros: Double,
        precioPorLitro: Double,
        fecha: LocalDateTime
    ): CargaCombustible? {

        if (listaGasolineras.value.none { it.id == gasolineraId }) return null
        if (litros <= 0 || precioPorLitro <= 0) return null

        val nueva = CargaCombustible(
            id = siguienteIdCarga++,
            gasolineraId = gasolineraId,
            tipoCombustible = tipoCombustible,
            litros = litros,
            precioPorLitro = precioPorLitro,
            fecha = fecha
        )

        listaCargas.value = listaCargas.value + nueva
        return nueva
    }

    // HISTORIAL DE PRECIOS

    override fun registrosPrecio(): Flow<List<RegistroPrecio>> =
        listaPrecios

    override fun registrosPrecioDe(
        gasolineraId: Int,
        tipoCombustible: TipoCombustible?
    ): Flow<List<RegistroPrecio>> =
        listaPrecios.map { lista ->
            lista.filter {
                it.gasolineraId == gasolineraId &&
                        (tipoCombustible == null ||
                                it.tipoCombustible == tipoCombustible)
            }
        }

    private fun registrarPrecios(
        gasolinera: Gasolinera,
        fecha: LocalDateTime
    ) {
        val nuevos = mutableListOf<RegistroPrecio>()

        val precios = listOf(
            TipoCombustible.REGULAR to gasolinera.precioRegular,
            TipoCombustible.PREMIUM to gasolinera.precioPremium,
            TipoCombustible.DIESEL to gasolinera.precioDiesel
        )

        precios.forEach { (tipo, precio) ->
            if (precio != null) {
                nuevos.add(
                    RegistroPrecio(
                        id = siguienteIdPrecio++,
                        gasolineraId = gasolinera.id,
                        tipoCombustible = tipo,
                        precio = precio,
                        fecha = fecha
                    )
                )
            }
        }

        listaPrecios.value = listaPrecios.value + nuevos
    }
}
