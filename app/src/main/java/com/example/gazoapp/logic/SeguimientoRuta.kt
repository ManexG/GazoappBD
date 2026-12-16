package com.example.gazoapp.logic

import com.example.gazoapp.model.Ruta
import com.example.gazoapp.model.Ubicacion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot

const val PRECISION_MAXIMA_M = 50f
const val DESVIO_M = 75.0
const val LLEGADA_M = 50.0
const val LECTURAS_CONSECUTIVAS = 2
const val INTERVALO_RECALCULO_MS = 30_000L

private const val METROS_POR_GRADO = 6_371_000.0 * PI / 180

/** Aproximación plana, suficiente para distancias de ciudad. */
fun distanciaMetros(a: Ubicacion, b: Ubicacion): Double = hypot(
    (b.longitud - a.longitud) * cos((a.latitud + b.latitud) / 2 * PI / 180),
    b.latitud - a.latitud
) * METROS_POR_GRADO

fun lecturaPrecisa(u: Ubicacion): Boolean = (u.precisionMetros ?: 0f) <= PRECISION_MAXIMA_M

private class Proyeccion(val tramo: Int, val punto: Ubicacion, val distancia: Double)

/** Punto de la polilínea más cercano a [posicion], buscando desde el tramo [desde]. */
private fun proyectar(posicion: Ubicacion, puntos: List<Ubicacion>, desde: Int): Proyeccion {
    val escala = cos(posicion.latitud * PI / 180)
    return (desde until puntos.size - 1).map { i ->
        val a = puntos[i]
        val b = puntos[i + 1]
        val dx = (b.longitud - a.longitud) * escala
        val dy = b.latitud - a.latitud
        val largo = dx * dx + dy * dy
        val t = if (largo == 0.0) 0.0 else
            (((posicion.longitud - a.longitud) * escala * dx + (posicion.latitud - a.latitud) * dy) / largo)
                .coerceIn(0.0, 1.0)
        val punto = Ubicacion(
            a.latitud + (b.latitud - a.latitud) * t,
            a.longitud + (b.longitud - a.longitud) * t
        )
        Proyeccion(i, punto, distanciaMetros(posicion, punto))
    }.minBy { it.distancia }
}

private fun largoMetros(puntos: List<Ubicacion>) =
    puntos.zipWithNext { a, b -> distanciaMetros(a, b) }.sum()

/**
 * Estado de un trayecto: progreso sobre la ruta, desvíos y llegada. No consulta
 * nada; [procesar] indica cuándo conviene pedir una ruta nueva.
 * [inicioMs] es el momento en que se pidió la primera ruta.
 */
class SeguimientoRuta(private val destino: Ubicacion, ruta: Ruta, inicioMs: Long) {

    data class Paso(
        val restante: Ruta,
        val fueraDeRuta: Boolean,
        val recalcular: Boolean,
        val llego: Boolean
    )

    private var ruta = ruta
    private var tramo = 0
    private var restante = ruta
    private var desvios = 0
    private var cercanas = 0
    private var ultimaSolicitudMs = inicioMs

    fun reemplazar(nueva: Ruta) {
        ruta = nueva
        restante = nueva
        tramo = 0
        desvios = 0
    }

    /** `null` si la lectura es demasiado imprecisa para usarse. */
    fun procesar(lectura: Ubicacion, ahoraMs: Long): Paso? {
        if (!lecturaPrecisa(lectura)) return null

        val proyeccion = proyectar(lectura, ruta.puntos, tramo)
        val fuera = proyeccion.distancia > DESVIO_M
        if (fuera) {
            desvios++
        } else {
            desvios = 0
            tramo = proyeccion.tramo
            val puntos = listOf(proyeccion.punto) + ruta.puntos.drop(tramo + 1)
            val total = largoMetros(ruta.puntos)
            val fraccion = if (total == 0.0) 0.0 else largoMetros(puntos) / total
            restante = Ruta(ruta.distanciaKm * fraccion, ruta.duracionMinutos * fraccion, puntos)
        }

        cercanas = if (distanciaMetros(lectura, destino) <= LLEGADA_M) cercanas + 1 else 0
        val llego = cercanas >= LECTURAS_CONSECUTIVAS

        val recalcular = cercanas == 0 && desvios >= LECTURAS_CONSECUTIVAS &&
            ahoraMs - ultimaSolicitudMs >= INTERVALO_RECALCULO_MS
        if (recalcular) {
            ultimaSolicitudMs = ahoraMs
            desvios = 0
        }
        return Paso(restante, fuera, recalcular, llego)
    }
}
