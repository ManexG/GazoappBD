package com.example.gazoapp.data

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

/**
 * Contrato entre la capa de datos (Room) y el ViewModel/UI.
 *
 * - Lecturas: `Flow` que emite de nuevo ante cualquier cambio en la tabla.
 * - Escrituras: `suspend`. Un dato inválido o una estación inexistente se
 *   informa con `null` / `false`; un fallo de la base de datos lanza excepción.
 * - Registrar una carga marca la estación como visitada en la misma transacción.
 * - Alta y edición de estación guardan sus `RegistroPrecio` en una transacción.
 * - Eliminar una estación borra en cascada sus evaluaciones, reportes, cargas
 *   y registros de precio (lo garantiza la base de datos).
 */
interface RepositorioGazo {

    // Gasolineras

    fun gasolineras(): Flow<List<Gasolinera>>

    fun gasolinera(id: Int): Flow<Gasolinera?>

    suspend fun agregarGasolinera(
        nombre: String,
        direccion: String,
        municipio: String,
        distanciaDesvioIdaKm: Double,
        marca: String = "",
        precioRegular: Double? = null,
        precioPremium: Double? = null,
        precioDiesel: Double? = null,
        activa: Boolean = true,
        fecha: LocalDateTime = LocalDateTime.now()
    ): Gasolinera?

    suspend fun actualizarGasolinera(
        id: Int,
        nombre: String,
        direccion: String,
        municipio: String,
        distanciaDesvioIdaKm: Double,
        marca: String = "",
        precioRegular: Double? = null,
        precioPremium: Double? = null,
        precioDiesel: Double? = null,
        activa: Boolean = true,
        fecha: LocalDateTime = LocalDateTime.now()
    ): Boolean

    suspend fun eliminarGasolinera(id: Int): Boolean

    // INEGI (DENUE)

    /**
     * Consulta sin guardar nada en Room. [entidad] es la clave INEGI de dos
     * dígitos ("01".."32"). Lanza excepción si la consulta falla.
     */
    suspend fun buscarEnInegi(entidad: String): List<ResultadoInegi>

    /** Guarda en Room las gasolineras de INEGI a [metros] del punto; devuelve cuántas encontró. */
    suspend fun guardarCercanas(lat: Double, lon: Double, metros: Int): Int

    /** Devuelve el id local; inserta la estación solo si su `idInegi` no existe. */
    suspend fun obtenerOCrearDesdeInegi(resultado: ResultadoInegi): Int

    // Rutas (OpenRouteService)

    /** No toca Room. Devuelve al menos una ruta; lanza excepción si la consulta falla. */
    suspend fun trazarRutas(
        origen: Ubicacion,
        destino: Ubicacion,
        alternativas: Boolean = false
    ): List<Ruta>

    // Favoritas y visitadas

    /** Ordenadas por nombre. */
    fun favoritas(): Flow<List<Gasolinera>>

    /** La visita más reciente primero. */
    fun visitadas(): Flow<List<Gasolinera>>

    /** `false` si la estación no existe (igual que [marcarVisitada]). */
    suspend fun actualizarFavorita(id: Int, esFavorita: Boolean): Boolean

    suspend fun marcarVisitada(id: Int, fechaHora: LocalDateTime = LocalDateTime.now()): Boolean

    // Evaluaciones de servicio

    fun evaluaciones(): Flow<List<Evaluacion>>

    fun evaluacionesDe(gasolineraId: Int): Flow<List<Evaluacion>>

    suspend fun agregarEvaluacion(
        gasolineraId: Int,
        atencion: Int,
        limpieza: Int,
        rapidez: Int,
        comentario: String? = null,
        fecha: LocalDateTime = LocalDateTime.now()
    ): Evaluacion?

    // Reportes de saturación

    fun reportes(): Flow<List<ReporteSaturacion>>

    fun reportesDe(gasolineraId: Int): Flow<List<ReporteSaturacion>>

    suspend fun agregarReporteSaturacion(
        gasolineraId: Int,
        vehiculosEnEspera: Int,
        esperaMinutos: Int,
        fechaHora: LocalDateTime = LocalDateTime.now()
    ): ReporteSaturacion?

    // Mis cargas

    fun cargas(): Flow<List<CargaCombustible>>

    fun cargasDe(gasolineraId: Int): Flow<List<CargaCombustible>>

    suspend fun agregarCargaCombustible(
        gasolineraId: Int,
        tipoCombustible: TipoCombustible,
        litros: Double,
        precioPorLitro: Double,
        fecha: LocalDateTime = LocalDateTime.now()
    ): CargaCombustible?

    // Historial de precios

    fun registrosPrecio(): Flow<List<RegistroPrecio>>

    fun registrosPrecioDe(
        gasolineraId: Int,
        tipoCombustible: TipoCombustible? = null
    ): Flow<List<RegistroPrecio>>
}
