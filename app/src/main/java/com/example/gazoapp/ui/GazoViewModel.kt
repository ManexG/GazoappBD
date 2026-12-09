
package com.example.gazoapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gazoapp.data.RepositorioGazo
import com.example.gazoapp.model.TipoCombustible
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class GazoViewModel(
    private val repositorio: RepositorioGazo
) : ViewModel() {



    val gasolineras = repositorio.gasolineras()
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
