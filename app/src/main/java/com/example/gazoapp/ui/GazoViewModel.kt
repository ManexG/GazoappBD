
package com.example.gazoapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gazoapp.data.RepositorioGazo
import com.example.gazoapp.data.location.ProveedorUbicacion
import com.example.gazoapp.logic.SeguimientoEnVivo
import com.example.gazoapp.model.ResultadoInegi
import com.example.gazoapp.model.Ruta
import com.example.gazoapp.model.TipoCombustible
import com.example.gazoapp.model.Ubicacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.shareIn

sealed interface EstadoBusquedaInegi {
    data object Inicial : EstadoBusquedaInegi
    data object Cargando : EstadoBusquedaInegi
    data class Exito(val resultados: List<ResultadoInegi>) : EstadoBusquedaInegi
    data class Error(val mensaje: String) : EstadoBusquedaInegi
}

sealed interface EstadoRuta {
    data object Inicial : EstadoRuta
    data object Cargando : EstadoRuta
    data class Exito(val rutas: List<Ruta>) : EstadoRuta
    data class Error(val mensaje: String) : EstadoRuta
}

class GazoViewModel(
    private val repositorio: RepositorioGazo,
    private val proveedorUbicacion: ProveedorUbicacion
) : ViewModel() {



    val gasolineras = repositorio.gasolineras()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val favoritas = repositorio.favoritas()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val visitadas = repositorio.visitadas()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val evaluaciones = repositorio.evaluaciones()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val reportes = repositorio.reportes()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val cargas = repositorio.cargas()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    val registrosPrecio = repositorio.registrosPrecio()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )


    private val _guardando = MutableStateFlow(false)
    val guardando: StateFlow<Boolean> = _guardando.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun limpiarError() {
        _error.value = null
    }



    private val _busquedaInegi = MutableStateFlow<EstadoBusquedaInegi>(EstadoBusquedaInegi.Inicial)
    val busquedaInegi: StateFlow<EstadoBusquedaInegi> = _busquedaInegi.asStateFlow()
    private var trabajoBusqueda: Job? = null

    fun buscarEnInegi(entidad: String) {
        trabajoBusqueda?.cancel()
        _busquedaInegi.value = EstadoBusquedaInegi.Cargando
        trabajoBusqueda = viewModelScope.launch {
            _busquedaInegi.value = try {
                EstadoBusquedaInegi.Exito(repositorio.buscarEnInegi(entidad))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                EstadoBusquedaInegi.Error(e.message ?: "No se pudo consultar INEGI.")
            }
        }
    }

    private val _errorCercanas = MutableStateFlow<String?>(null)
    val errorCercanas: StateFlow<String?> = _errorCercanas.asStateFlow()

    /** Trae de INEGI las estaciones cercanas; al guardarse en Room, el mapa las pinta solo. */
    fun buscarCercanas(centro: Ubicacion, metros: Int = 5000) {
        viewModelScope.launch {
            _errorCercanas.value = try {
                repositorio.guardarCercanas(centro.latitud, centro.longitud, metros)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: "No se pudieron buscar estaciones cercanas."
            }
        }
    }

    /** [alTerminar] recibe el id local para navegar al Detalle. */
    fun seleccionarInegi(resultado: ResultadoInegi, alTerminar: (Int) -> Unit) =
        escribir(accion = { alTerminar(repositorio.obtenerOCrearDesdeInegi(resultado)) })

    private val _ruta = MutableStateFlow<EstadoRuta>(EstadoRuta.Inicial)
    val ruta: StateFlow<EstadoRuta> = _ruta.asStateFlow()
    private var trabajoRuta: Job? = null

    fun trazarRutas(origen: Ubicacion, destino: Ubicacion, alternativas: Boolean = false) {
        trabajoRuta?.cancel()
        _ruta.value = EstadoRuta.Cargando
        trabajoRuta = viewModelScope.launch {
            _ruta.value = try {
                EstadoRuta.Exito(repositorio.trazarRutas(origen, destino, alternativas))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                EstadoRuta.Error(e.message ?: "No se pudo trazar la ruta.")
            }
        }
    }

    fun limpiarRuta() {
        trabajoRuta?.cancel()
        _ruta.value = EstadoRuta.Inicial
    }

    /** Ruta en vivo con GPS: `iniciar`, `detener`, `otraRuta`, `elegirRuta` y `estado`. */
    private val _errorUbicacion = MutableStateFlow<String?>(null)
    val errorUbicacion: StateFlow<String?> = _errorUbicacion.asStateFlow()

    private val ubicacionesCompartidas = proveedorUbicacion.ubicaciones()
        .onStart {
            _errorUbicacion.value = null
        }
        .catch { e ->
            _errorUbicacion.value =
                e.message ?: "No se pudo obtener la ubicación GPS."
        }
        .shareIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 0),
            replay = 1
        )

    val seguimiento = SeguimientoEnVivo(
        scope = viewModelScope,
        ubicaciones = { ubicacionesCompartidas },
        trazar = repositorio::trazarRutas,
        marcarVisitada = { repositorio.marcarVisitada(it) }
    )

    /**
     * Lecturas GPS compartidas para seguimiento y detección de carga.
     * Permanece activa mientras haya una pantalla suscrita.
     */
    fun ubicaciones(): Flow<Ubicacion> = ubicacionesCompartidas

    fun gasolinera(id: Int) =
        repositorio.gasolinera(id)
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                null
            )


    private fun <T> escribir(
        accion: suspend () -> T,
        resultadoValido: (T) -> Boolean = { true }
    ): Job = viewModelScope.launch {

        if (_guardando.value) return@launch

        _guardando.value = true
        _error.value = null

        try {
            val resultado = accion()

            if (!resultadoValido(resultado)) {
                _error.value = "No se pudo completar la operación. Verifica los datos."
            }

        } catch (e: Exception) {
            _error.value = e.message ?: "Ocurrió un error al guardar los datos."
        } finally {
            _guardando.value = false
        }
    }


    fun agregarGasolinera(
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
    ) = escribir(
        accion = {
            repositorio.agregarGasolinera(
                nombre,
                direccion,
                municipio,
                distanciaDesvioIdaKm,
                marca,
                precioRegular,
                precioPremium,
                precioDiesel,
                activa,
                fecha
            )
        },
        resultadoValido = { it != null }
    )

    fun actualizarGasolinera(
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
    ) = escribir(
        accion = {
            repositorio.actualizarGasolinera(
                id,
                nombre,
                direccion,
                municipio,
                distanciaDesvioIdaKm,
                marca,
                precioRegular,
                precioPremium,
                precioDiesel,
                activa,
                fecha
            )
        },
        resultadoValido = { it }
    )

    fun eliminarGasolinera(id: Int) =
        escribir(
            accion = { repositorio.eliminarGasolinera(id) },
            resultadoValido = { it }
        )


    fun actualizarFavorita(id: Int, esFavorita: Boolean) =
        escribir(
            accion = { repositorio.actualizarFavorita(id, esFavorita) },
            resultadoValido = { it }
        )


    fun agregarEvaluacion(
        gasolineraId: Int,
        atencion: Int,
        limpieza: Int,
        rapidez: Int,
        comentario: String? = null,
        fecha: LocalDateTime = LocalDateTime.now()
    ) = escribir(
        accion = {
            repositorio.agregarEvaluacion(
                gasolineraId,
                atencion,
                limpieza,
                rapidez,
                comentario,
                fecha
            )
        },
        resultadoValido = { it != null }
    )



    fun agregarReporteSaturacion(
        gasolineraId: Int,
        vehiculosEnEspera: Int,
        esperaMinutos: Int,
        fechaHora: LocalDateTime = LocalDateTime.now()
    ) = escribir(
        accion = {
            repositorio.agregarReporteSaturacion(
                gasolineraId,
                vehiculosEnEspera,
                esperaMinutos,
                fechaHora
            )
        },
        resultadoValido = { it != null }
    )


    fun agregarCargaCombustible(
        gasolineraId: Int,
        tipoCombustible: TipoCombustible,
        litros: Double,
        precioPorLitro: Double,
        fecha: LocalDateTime = LocalDateTime.now()
    ) = escribir(
        accion = {
            repositorio.agregarCargaCombustible(
                gasolineraId,
                tipoCombustible,
                litros,
                precioPorLitro,
                fecha
            )
        },
        resultadoValido = { it != null }
    )
}
