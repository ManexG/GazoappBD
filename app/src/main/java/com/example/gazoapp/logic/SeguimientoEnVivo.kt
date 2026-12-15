package com.example.gazoapp.logic

import com.example.gazoapp.model.Gasolinera
import com.example.gazoapp.model.Ruta
import com.example.gazoapp.model.Ubicacion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface EstadoSeguimiento {
    data object Inactivo : EstadoSeguimiento

    /** Esperando una lectura precisa del GPS o la primera ruta. */
    data object Buscando : EstadoSeguimiento

    /** [ruta] es lo que falta por recorrer; [alternativas], las de "Otra ruta". */
    data class EnRuta(
        val posicion: Ubicacion,
        val ruta: Ruta,
        val alternativas: List<Ruta> = emptyList(),
        val aviso: String? = null
    ) : EstadoSeguimiento

    data class Llegada(val gasolineraId: Int) : EstadoSeguimiento

    data class Error(val mensaje: String) : EstadoSeguimiento
}

/** Une el GPS, el servicio de rutas y la marca de visita mientras dura un trayecto. */
class SeguimientoEnVivo(
    private val scope: CoroutineScope,
    private val ubicaciones: () -> Flow<Ubicacion>,
    private val trazar: suspend (Ubicacion, Ubicacion, Boolean) -> List<Ruta>,
    private val marcarVisitada: suspend (Int) -> Unit,
    private val ahoraMs: () -> Long = { System.nanoTime() / 1_000_000 }
) {
    private val _estado = MutableStateFlow<EstadoSeguimiento>(EstadoSeguimiento.Inactivo)
    val estado: StateFlow<EstadoSeguimiento> = _estado.asStateFlow()

    private var trayecto: Job? = null
    private var consulta: Job? = null
    private var seguimiento: SeguimientoRuta? = null
    private var destino: Ubicacion? = null

    fun iniciar(gasolinera: Gasolinera) {
        detener()
        val latitud = gasolinera.latitud
        val longitud = gasolinera.longitud
        if (latitud == null || longitud == null) {
            _estado.value = EstadoSeguimiento.Error("Esta gasolinera no tiene ubicación registrada.")
            return
        }
        val meta = Ubicacion(latitud, longitud)
        destino = meta
        _estado.value = EstadoSeguimiento.Buscando

        trayecto = scope.launch {
            try {
                coroutineScope {
                    ubicaciones().first { lectura ->
                        val actual = seguimiento
                        if (actual == null) {
                            if (lecturaPrecisa(lectura)) comenzar(lectura, meta)
                            return@first false
                        }
                        val paso = actual.procesar(lectura, ahoraMs()) ?: return@first false
                        enRuta {
                            it.copy(
                                posicion = lectura,
                                ruta = paso.restante,
                                aviso = if (paso.fueraDeRuta) it.aviso else null
                            )
                        }
                        if (paso.recalcular && consulta?.isActive != true) {
                            consulta = scope.launch { recalcular(lectura, meta) }
                        }
                        paso.llego
                    }
                }
                consulta?.cancel()
                marcarVisitada(gasolinera.id)
                _estado.value = EstadoSeguimiento.Llegada(gasolinera.id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                consulta?.cancel()
                _estado.value = EstadoSeguimiento.Error(e.message ?: "No se pudo seguir la ruta.")
            }
        }
    }

    fun detener() {
        trayecto?.cancel()
        consulta?.cancel()
        seguimiento = null
        destino = null
        _estado.value = EstadoSeguimiento.Inactivo
    }

    /** Pide rutas alternativas desde la posición actual; se eligen con [elegirRuta]. */
    fun otraRuta() {
        val actual = _estado.value as? EstadoSeguimiento.EnRuta ?: return
        val meta = destino ?: return
        consulta?.cancel()
        consulta = scope.launch {
            intentar {
                val rutas = trazar(actual.posicion, meta, true)
                enRuta { it.copy(alternativas = rutas, aviso = null) }
            }
        }
    }

    fun elegirRuta(ruta: Ruta) {
        seguimiento?.reemplazar(ruta)
        enRuta { it.copy(ruta = ruta, alternativas = emptyList(), aviso = null) }
    }

    private suspend fun comenzar(origen: Ubicacion, meta: Ubicacion) {
        val inicio = ahoraMs()
        val ruta = trazar(origen, meta, false).first()
        seguimiento = SeguimientoRuta(meta, ruta, inicio)
        _estado.value = EstadoSeguimiento.EnRuta(origen, ruta)
    }

    private suspend fun recalcular(desde: Ubicacion, meta: Ubicacion) = intentar {
        val nueva = trazar(desde, meta, false).first()
        seguimiento?.reemplazar(nueva)
        enRuta { it.copy(ruta = nueva, alternativas = emptyList(), aviso = null) }
    }

    /** Si la consulta falla se conserva la ruta anterior y solo se avisa. */
    private suspend fun intentar(bloque: suspend () -> Unit) {
        try {
            bloque()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            enRuta { it.copy(aviso = "Sin ruta nueva. ${e.message.orEmpty()}".trim()) }
        }
    }

    private fun enRuta(cambio: (EstadoSeguimiento.EnRuta) -> EstadoSeguimiento.EnRuta) =
        _estado.update { if (it is EstadoSeguimiento.EnRuta) cambio(it) else it }
}
