package com.example.gazoapp.data

import androidx.room3.withWriteTransaction
import com.example.gazoapp.BuildConfig
import com.example.gazoapp.data.local.GazoDatabase
import com.example.gazoapp.data.remote.ClienteInegi
import com.example.gazoapp.data.remote.ClienteOrs
import com.example.gazoapp.model.CargaCombustible
import com.example.gazoapp.model.Evaluacion
import com.example.gazoapp.model.Gasolinera
import com.example.gazoapp.model.RegistroPrecio
import com.example.gazoapp.model.ResultadoInegi
import com.example.gazoapp.model.Ruta
import com.example.gazoapp.model.ReporteSaturacion
import com.example.gazoapp.model.TipoCombustible
import com.example.gazoapp.model.Ubicacion
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

class RepositorioGazoRoom(
    private val db: GazoDatabase,
    private val inegi: ClienteInegi = ClienteInegi(BuildConfig.INEGI_TOKEN),
    private val ors: ClienteOrs = ClienteOrs(BuildConfig.ORS_TOKEN)
) : RepositorioGazo {

    private val gasolineras = db.gasolineraDao()
    private val evaluaciones = db.evaluacionDao()
    private val reportes = db.reporteSaturacionDao()
    private val cargas = db.cargaCombustibleDao()
    private val registrosPrecio = db.registroPrecioDao()

    // Gasolineras

    override fun gasolineras(): Flow<List<Gasolinera>> = gasolineras.observarTodas()

    override fun gasolinera(id: Int): Flow<Gasolinera?> = gasolineras.observar(id)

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
        if (!datosGasolineraValidos(
                nombre, direccion, municipio, distanciaDesvioIdaKm,
                precioRegular, precioPremium, precioDiesel
            )
        ) return null

        val nueva = Gasolinera(
            nombre = nombre.trim(),
            marca = marca.trim(),
            direccion = direccion.trim(),
            municipio = municipio.trim(),
            precioRegular = precioRegular,
            precioPremium = precioPremium,
            precioDiesel = precioDiesel,
            distanciaDesvioIdaKm = distanciaDesvioIdaKm,
            activa = activa
        )

        return db.withWriteTransaction {
            val guardada = nueva.copy(id = gasolineras.insertar(nueva).toInt())
            registrarCambiosDePrecio(anterior = null, nueva = guardada, fecha = fecha)
            guardada
        }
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
        if (!datosGasolineraValidos(
                nombre, direccion, municipio, distanciaDesvioIdaKm,
                precioRegular, precioPremium, precioDiesel
            )
        ) return false

        return db.withWriteTransaction {
            val anterior = gasolineras.buscar(id) ?: return@withWriteTransaction false
            val actualizada = anterior.copy(
                nombre = nombre.trim(),
                marca = marca.trim(),
                direccion = direccion.trim(),
                municipio = municipio.trim(),
                precioRegular = precioRegular,
                precioPremium = precioPremium,
                precioDiesel = precioDiesel,
                distanciaDesvioIdaKm = distanciaDesvioIdaKm,
                activa = activa
            )
            gasolineras.actualizar(actualizada)
            registrarCambiosDePrecio(anterior, actualizada, fecha)
            true
        }
    }

    override suspend fun eliminarGasolinera(id: Int): Boolean =
        gasolineras.eliminar(id) > 0

    // INEGI (DENUE)

    override suspend fun buscarEnInegi(entidad: String): List<ResultadoInegi> =
        inegi.buscar(entidad)

    override suspend fun guardarCercanas(lat: Double, lon: Double, metros: Int): Int =
        inegi.cercanas(lat, lon, metros).onEach { obtenerOCrearDesdeInegi(it) }.size

    override suspend fun obtenerOCrearDesdeInegi(resultado: ResultadoInegi): Int =
        db.withWriteTransaction {
            gasolineras.buscarPorIdInegi(resultado.idInegi)?.id
                // INEGI no trae precios ni distancia de desvío: no aplica la validación del alta manual.
                ?: gasolineras.insertar(
                    Gasolinera(
                        nombre = resultado.nombre,
                        direccion = resultado.direccion,
                        municipio = resultado.municipio,
                        distanciaDesvioIdaKm = 0.0,
                        idInegi = resultado.idInegi,
                        latitud = resultado.latitud,
                        longitud = resultado.longitud
                    )
                ).toInt()
        }

    // Rutas

    override suspend fun trazarRutas(
        origen: Ubicacion,
        destino: Ubicacion,
        alternativas: Boolean
    ): List<Ruta> = ors.trazar(origen, destino, alternativas)

    // Favoritas y visitadas

    override fun favoritas(): Flow<List<Gasolinera>> = gasolineras.observarFavoritas()

    override fun visitadas(): Flow<List<Gasolinera>> = gasolineras.observarVisitadas()

    override suspend fun actualizarFavorita(id: Int, esFavorita: Boolean): Boolean =
        gasolineras.actualizarFavorita(id, esFavorita) > 0

    override suspend fun marcarVisitada(id: Int, fechaHora: LocalDateTime): Boolean =
        gasolineras.marcarVisitada(id, fechaHora) > 0

    // Evaluaciones de servicio

    override fun evaluaciones(): Flow<List<Evaluacion>> = evaluaciones.observarTodas()

    override fun evaluacionesDe(gasolineraId: Int): Flow<List<Evaluacion>> =
        evaluaciones.observarDe(gasolineraId)

    override suspend fun agregarEvaluacion(
        gasolineraId: Int,
        atencion: Int,
        limpieza: Int,
        rapidez: Int,
        comentario: String?,
        fecha: LocalDateTime
    ): Evaluacion? {
        if (atencion !in 1..5 || limpieza !in 1..5 || rapidez !in 1..5) return null

        return conEstacion(gasolineraId) {
            val evaluacion = Evaluacion(
                gasolineraId = gasolineraId,
                atencion = atencion,
                limpieza = limpieza,
                rapidez = rapidez,
                comentario = comentario,
                fecha = fecha
            )
            evaluacion.copy(id = evaluaciones.insertar(evaluacion).toInt())
        }
    }

    // Reportes de saturación

    override fun reportes(): Flow<List<ReporteSaturacion>> = reportes.observarTodos()

    override fun reportesDe(gasolineraId: Int): Flow<List<ReporteSaturacion>> =
        reportes.observarDe(gasolineraId)

    override suspend fun agregarReporteSaturacion(
        gasolineraId: Int,
        vehiculosEnEspera: Int,
        esperaMinutos: Int,
        fechaHora: LocalDateTime
    ): ReporteSaturacion? {
        if (vehiculosEnEspera < 0 || esperaMinutos < 0) return null

        return conEstacion(gasolineraId) {
            val reporte = ReporteSaturacion(
                gasolineraId = gasolineraId,
                vehiculosEnEspera = vehiculosEnEspera,
                esperaMinutos = esperaMinutos,
                fechaHora = fechaHora
            )
            reporte.copy(id = reportes.insertar(reporte).toInt())
        }
    }

    // Mis cargas

    override fun cargas(): Flow<List<CargaCombustible>> = cargas.observarTodas()

    override fun cargasDe(gasolineraId: Int): Flow<List<CargaCombustible>> =
        cargas.observarDe(gasolineraId)

    override suspend fun agregarCargaCombustible(
        gasolineraId: Int,
        tipoCombustible: TipoCombustible,
        litros: Double,
        precioPorLitro: Double,
        fecha: LocalDateTime
    ): CargaCombustible? {
        if (!litros.isFinite() || litros <= 0) return null
        if (!precioPorLitro.isFinite() || precioPorLitro <= 0) return null

        return conEstacion(gasolineraId) {
            val carga = CargaCombustible(
                gasolineraId = gasolineraId,
                tipoCombustible = tipoCombustible,
                litros = litros,
                precioPorLitro = precioPorLitro,
                fecha = fecha
            )
            gasolineras.marcarVisitada(gasolineraId, fecha)
            carga.copy(id = cargas.insertar(carga).toInt())
        }
    }

    // Historial de precios

    override fun registrosPrecio(): Flow<List<RegistroPrecio>> = registrosPrecio.observarTodos()

    override fun registrosPrecioDe(
        gasolineraId: Int,
        tipoCombustible: TipoCombustible?
    ): Flow<List<RegistroPrecio>> =
        if (tipoCombustible == null) {
            registrosPrecio.observarDe(gasolineraId)
        } else {
            registrosPrecio.observarDe(gasolineraId, tipoCombustible)
        }

    // Internos

    private suspend fun <T> conEstacion(gasolineraId: Int, bloque: suspend () -> T): T? =
        db.withWriteTransaction {
            if (gasolineras.buscar(gasolineraId) == null) null else bloque()
        }

    /** Guarda un `RegistroPrecio` por cada combustible con precio nuevo o modificado. */
    private suspend fun registrarCambiosDePrecio(
        anterior: Gasolinera?,
        nueva: Gasolinera,
        fecha: LocalDateTime
    ) {
        for (tipo in TipoCombustible.entries) {
            val precio = nueva.precioPorTipo(tipo) ?: continue
            if (precio == anterior?.precioPorTipo(tipo)) continue
            registrosPrecio.insertar(
                RegistroPrecio(
                    gasolineraId = nueva.id,
                    tipoCombustible = tipo,
                    precio = precio,
                    fecha = fecha
                )
            )
        }
    }

    private fun datosGasolineraValidos(
        nombre: String,
        direccion: String,
        municipio: String,
        distanciaDesvioIdaKm: Double,
        precioRegular: Double?,
        precioPremium: Double?,
        precioDiesel: Double?
    ): Boolean {
        if (nombre.isBlank() || direccion.isBlank() || municipio.isBlank()) return false
        if (!distanciaDesvioIdaKm.isFinite() || distanciaDesvioIdaKm < 0) return false

        val precios = listOfNotNull(precioRegular, precioPremium, precioDiesel)
        if (precios.isEmpty()) return false
        return precios.all { it.isFinite() && it > 0 }
    }
}
