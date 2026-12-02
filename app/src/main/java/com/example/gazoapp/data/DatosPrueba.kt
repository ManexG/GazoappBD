package com.example.gazoapp.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.example.gazoapp.data.local.Convertidores
import com.example.gazoapp.model.TipoCombustible
import java.time.LocalDateTime

/**
 * Carga ~9 gasolineras ficticias en el repositorio, cubriendo los escenarios
 * exigidos por el plan de trabajo: el ejemplo A/B/C del README §1, un empate
 * de precio mínimo, una estación inactiva, una sin evaluaciones, una con un
 * solo combustible disponible, además de cargas e historial de precio.
 */
object DatosPrueba {

    fun cargar(repositorio: GazoRepository) {
        val ahora = LocalDateTime.now()

        // A/B/C: ejemplo del README §1 (20 L de regular, distinto desvío y espera).
        val a = repositorio.agregarGasolinera(
            nombre = "Estación A",
            marca = "Pemex",
            direccion = "Av. Reforma 100",
            municipio = "Centro",
            precioRegular = 23.50,
            precioPremium = 25.40,
            precioDiesel = 24.20,
            distanciaDesvioIdaKm = 6.0,
            fecha = ahora.minusDays(10)
        )
        val b = repositorio.agregarGasolinera(
            nombre = "Estación B",
            marca = "Shell",
            direccion = "Calle Juárez 220",
            municipio = "Centro",
            precioRegular = 23.40,
            precioPremium = 25.60,
            distanciaDesvioIdaKm = 1.0,
            fecha = ahora.minusDays(8)
        )
        val c = repositorio.agregarGasolinera(
            nombre = "Estación C",
            marca = "BP",
            direccion = "Blvd. Independencia 45",
            municipio = "Norte",
            precioRegular = 24.10,
            precioPremium = 26.00,
            precioDiesel = 24.50,
            distanciaDesvioIdaKm = 2.0,
            fecha = ahora.minusDays(7)
        )

        // Historial de precios: A baja de precio, B sube (demuestran ambas tendencias).
        if (a != null) {
            repositorio.actualizarGasolinera(
                id = a.id, nombre = a.nombre, marca = a.marca, direccion = a.direccion,
                municipio = a.municipio, precioRegular = 23.20, precioPremium = a.precioPremium,
                precioDiesel = a.precioDiesel, distanciaDesvioIdaKm = a.distanciaDesvioIdaKm,
                activa = true, fecha = ahora.minusDays(2)
            )
        }
        if (b != null) {
            repositorio.actualizarGasolinera(
                id = b.id, nombre = b.nombre, marca = b.marca, direccion = b.direccion,
                municipio = b.municipio, precioRegular = 23.70, precioPremium = b.precioPremium,
                precioDiesel = b.precioDiesel, distanciaDesvioIdaKm = b.distanciaDesvioIdaKm,
                activa = true, fecha = ahora.minusDays(1)
            )
        }

        // D: empata el precio mínimo de regular con A ($23.20).
        val d = repositorio.agregarGasolinera(
            nombre = "Estación D",
            marca = "Mobil",
            direccion = "Av. Insurgentes 310",
            municipio = "Sur",
            precioRegular = 23.20,
            precioPremium = 25.90,
            precioDiesel = 24.80,
            distanciaDesvioIdaKm = 4.0,
            fecha = ahora.minusDays(5)
        )

        // E: inactiva (debe excluirse de comparaciones aunque tenga el precio más bajo).
        repositorio.agregarGasolinera(
            nombre = "Estación E",
            marca = "G500",
            direccion = "Camino Real 12",
            municipio = "Centro",
            precioRegular = 22.90,
            precioPremium = 24.80,
            precioDiesel = 23.90,
            distanciaDesvioIdaKm = 3.0,
            activa = false,
            fecha = ahora.minusDays(20)
        )

        // F: sin evaluaciones registradas.
        val f = repositorio.agregarGasolinera(
            nombre = "Estación F",
            marca = "Oxxo Gas",
            direccion = "Calle Hidalgo 88",
            municipio = "Oriente",
            precioRegular = 23.85,
            precioPremium = 25.75,
            precioDiesel = 24.60,
            distanciaDesvioIdaKm = 5.0,
            fecha = ahora.minusDays(6)
        )

        // G: ofrece un solo combustible (diésel).
        repositorio.agregarGasolinera(
            nombre = "Estación G",
            marca = "Diésel Express",
            direccion = "Carretera Poniente km 3",
            municipio = "Poniente",
            precioDiesel = 24.30,
            distanciaDesvioIdaKm = 8.0,
            fecha = ahora.minusDays(4)
        )

        // H, I: estaciones adicionales para completar el catálogo.
        val h = repositorio.agregarGasolinera(
            nombre = "Estación H",
            marca = "Arco",
            direccion = "Av. Constitución 500",
            municipio = "Centro",
            precioRegular = 23.60,
            precioPremium = 25.50,
            precioDiesel = 24.10,
            distanciaDesvioIdaKm = 3.5,
            fecha = ahora.minusDays(9)
        )
        repositorio.agregarGasolinera(
            nombre = "Estación I",
            marca = "Hidrosina",
            direccion = "Libramiento Sur 77",
            municipio = "Sur",
            precioRegular = 24.00,
            distanciaDesvioIdaKm = 7.0,
            fecha = ahora.minusDays(3)
        )

        // Evaluaciones de servicio (F queda deliberadamente sin ninguna).
        if (a != null) {
            repositorio.agregarEvaluacion(a.id, atencion = 5, limpieza = 4, rapidez = 4, fecha = ahora.minusDays(9))
            repositorio.agregarEvaluacion(a.id, atencion = 4, limpieza = 4, rapidez = 3, fecha = ahora.minusDays(4))
            repositorio.agregarEvaluacion(a.id, atencion = 5, limpieza = 5, rapidez = 5, fecha = ahora.minusDays(1))
        }
        if (b != null) {
            repositorio.agregarEvaluacion(b.id, atencion = 3, limpieza = 3, rapidez = 4, fecha = ahora.minusDays(6))
            repositorio.agregarEvaluacion(b.id, atencion = 4, limpieza = 3, rapidez = 4, fecha = ahora.minusDays(2))
        }
        if (c != null) {
            repositorio.agregarEvaluacion(c.id, atencion = 2, limpieza = 3, rapidez = 2, fecha = ahora.minusDays(5))
        }
        if (d != null) {
            repositorio.agregarEvaluacion(d.id, atencion = 4, limpieza = 4, rapidez = 4, fecha = ahora.minusDays(3))
        }
        if (h != null) {
            repositorio.agregarEvaluacion(h.id, atencion = 5, limpieza = 4, rapidez = 5, fecha = ahora.minusDays(1))
        }

        // Reportes de saturación: baja, media y alta.
        if (a != null) repositorio.agregarReporteSaturacion(a.id, vehiculosEnEspera = 7, esperaMinutos = 15, fechaHora = ahora.minusMinutes(20))
        if (b != null) repositorio.agregarReporteSaturacion(b.id, vehiculosEnEspera = 1, esperaMinutos = 3, fechaHora = ahora.minusMinutes(45))
        if (c != null) repositorio.agregarReporteSaturacion(c.id, vehiculosEnEspera = 4, esperaMinutos = 8, fechaHora = ahora.minusHours(2))
        if (f != null) repositorio.agregarReporteSaturacion(f.id, vehiculosEnEspera = 0, esperaMinutos = 0, fechaHora = ahora.minusDays(1))

        // Mis cargas: historial personal de abastecimientos ficticios.
        if (a != null) {
            repositorio.agregarCargaCombustible(a.id, TipoCombustible.REGULAR, litros = 20.0, precioPorLitro = 23.20, fecha = ahora.minusDays(1))
            repositorio.agregarCargaCombustible(a.id, TipoCombustible.PREMIUM, litros = 12.5, precioPorLitro = 25.40, fecha = ahora.minusDays(4))
        }
        if (b != null) {
            repositorio.agregarCargaCombustible(b.id, TipoCombustible.REGULAR, litros = 15.0, precioPorLitro = 23.70, fecha = ahora.minusDays(2))
        }
        if (h != null) {
            repositorio.agregarCargaCombustible(h.id, TipoCombustible.DIESEL, litros = 30.0, precioPorLitro = 24.10, fecha = ahora.minusDays(1))
        }
    }

    /**
     * Siembra los mismos datos que [cargar] directamente sobre la conexión que Room
     * entrega en `Callback.onCreate`: se ejecuta solo al crear el archivo de la base
     * de datos, así que no reaparece si el usuario borra las estaciones. El SAVEPOINT
     * hace la siembra atómica tanto dentro como fuera de una transacción abierta.
     */
    suspend fun sembrar(conexion: SQLiteConnection) {
        conexion.execSQL("SAVEPOINT datos_prueba")
        try {
            insertarDatos(conexion, LocalDateTime.now())
            conexion.execSQL("RELEASE datos_prueba")
        } catch (e: Throwable) {
            conexion.execSQL("ROLLBACK TO datos_prueba")
            conexion.execSQL("RELEASE datos_prueba")
            throw e
        }
    }

    private class Estacion(
        val id: Int,
        val nombre: String,
        val marca: String,
        val direccion: String,
        val municipio: String,
        val regular: Double?,
        val premium: Double?,
        val diesel: Double?,
        val distanciaKm: Double,
        val activa: Boolean = true,
        val fecha: LocalDateTime,
        val ajusteRegular: Pair<Double, LocalDateTime>? = null
    )

    private fun insertarDatos(c: SQLiteConnection, ahora: LocalDateTime) {
        val estaciones = listOf(
            // A/B/C: ejemplo del README §1. A baja de precio y B sube (ambas tendencias).
            Estacion(1, "Estación A", "Pemex", "Av. Reforma 100", "Centro", 23.50, 25.40, 24.20, 6.0,
                fecha = ahora.minusDays(10), ajusteRegular = 23.20 to ahora.minusDays(2)),
            Estacion(2, "Estación B", "Shell", "Calle Juárez 220", "Centro", 23.40, 25.60, null, 1.0,
                fecha = ahora.minusDays(8), ajusteRegular = 23.70 to ahora.minusDays(1)),
            Estacion(3, "Estación C", "BP", "Blvd. Independencia 45", "Norte", 24.10, 26.00, 24.50, 2.0,
                fecha = ahora.minusDays(7)),
            // D: empata el precio mínimo de regular con A ($23.20).
            Estacion(4, "Estación D", "Mobil", "Av. Insurgentes 310", "Sur", 23.20, 25.90, 24.80, 4.0,
                fecha = ahora.minusDays(5)),
            // E: inactiva (debe excluirse aunque tenga el precio más bajo).
            Estacion(5, "Estación E", "G500", "Camino Real 12", "Centro", 22.90, 24.80, 23.90, 3.0,
                activa = false, fecha = ahora.minusDays(20)),
            // F: sin evaluaciones registradas.
            Estacion(6, "Estación F", "Oxxo Gas", "Calle Hidalgo 88", "Oriente", 23.85, 25.75, 24.60, 5.0,
                fecha = ahora.minusDays(6)),
            // G: ofrece un solo combustible (diésel).
            Estacion(7, "Estación G", "Diésel Express", "Carretera Poniente km 3", "Poniente", null, null, 24.30, 8.0,
                fecha = ahora.minusDays(4)),
            // H, I: estaciones adicionales para completar el catálogo.
            Estacion(8, "Estación H", "Arco", "Av. Constitución 500", "Centro", 23.60, 25.50, 24.10, 3.5,
                fecha = ahora.minusDays(9)),
            Estacion(9, "Estación I", "Hidrosina", "Libramiento Sur 77", "Sur", 24.00, null, null, 7.0,
                fecha = ahora.minusDays(3))
        )

        for (e in estaciones) {
            val regularActual = e.ajusteRegular?.first ?: e.regular
            ejecutar(
                c,
                "INSERT INTO gasolinera (id, nombre, marca, direccion, municipio, precioRegular, " +
                    "precioPremium, precioDiesel, distanciaDesvioIdaKm, activa) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                e.id, e.nombre, e.marca, e.direccion, e.municipio, regularActual,
                e.premium, e.diesel, e.distanciaKm, e.activa
            )
            e.regular?.let { precio(c, e.id, TipoCombustible.REGULAR, it, e.fecha) }
            e.premium?.let { precio(c, e.id, TipoCombustible.PREMIUM, it, e.fecha) }
            e.diesel?.let { precio(c, e.id, TipoCombustible.DIESEL, it, e.fecha) }
            e.ajusteRegular?.let { (nuevo, cuando) ->
                precio(c, e.id, TipoCombustible.REGULAR, nuevo, cuando)
            }
        }

        // Evaluaciones de servicio (F queda deliberadamente sin ninguna).
        evaluacion(c, 1, 5, 4, 4, ahora.minusDays(9))
        evaluacion(c, 1, 4, 4, 3, ahora.minusDays(4))
        evaluacion(c, 1, 5, 5, 5, ahora.minusDays(1))
        evaluacion(c, 2, 3, 3, 4, ahora.minusDays(6))
        evaluacion(c, 2, 4, 3, 4, ahora.minusDays(2))
        evaluacion(c, 3, 2, 3, 2, ahora.minusDays(5))
        evaluacion(c, 4, 4, 4, 4, ahora.minusDays(3))
        evaluacion(c, 8, 5, 4, 5, ahora.minusDays(1))

        // Reportes de saturación: baja, media y alta.
        reporte(c, 1, 7, 15, ahora.minusMinutes(20))
        reporte(c, 2, 1, 3, ahora.minusMinutes(45))
        reporte(c, 3, 4, 8, ahora.minusHours(2))
        reporte(c, 6, 0, 0, ahora.minusDays(1))

        // Mis cargas: historial personal de abastecimientos ficticios.
        carga(c, 1, TipoCombustible.REGULAR, 20.0, 23.20, ahora.minusDays(1))
        carga(c, 1, TipoCombustible.PREMIUM, 12.5, 25.40, ahora.minusDays(4))
        carga(c, 2, TipoCombustible.REGULAR, 15.0, 23.70, ahora.minusDays(2))
        carga(c, 8, TipoCombustible.DIESEL, 30.0, 24.10, ahora.minusDays(1))
    }

    private fun precio(c: SQLiteConnection, gasolineraId: Int, tipo: TipoCombustible, precio: Double, fecha: LocalDateTime) =
        ejecutar(
            c,
            "INSERT INTO registro_precio (gasolineraId, tipoCombustible, precio, fecha) VALUES (?, ?, ?, ?)",
            gasolineraId, tipo, precio, fecha
        )

    private fun evaluacion(c: SQLiteConnection, gasolineraId: Int, atencion: Int, limpieza: Int, rapidez: Int, fecha: LocalDateTime) =
        ejecutar(
            c,
            "INSERT INTO evaluacion (gasolineraId, atencion, limpieza, rapidez, comentario, fecha) " +
                "VALUES (?, ?, ?, ?, ?, ?)",
            gasolineraId, atencion, limpieza, rapidez, null, fecha
        )

    private fun reporte(c: SQLiteConnection, gasolineraId: Int, vehiculos: Int, esperaMinutos: Int, fechaHora: LocalDateTime) =
        ejecutar(
            c,
            "INSERT INTO reporte_saturacion (gasolineraId, vehiculosEnEspera, esperaMinutos, fechaHora) " +
                "VALUES (?, ?, ?, ?)",
            gasolineraId, vehiculos, esperaMinutos, fechaHora
        )

    private fun carga(c: SQLiteConnection, gasolineraId: Int, tipo: TipoCombustible, litros: Double, precioPorLitro: Double, fecha: LocalDateTime) =
        ejecutar(
            c,
            "INSERT INTO carga_combustible (gasolineraId, tipoCombustible, litros, precioPorLitro, fecha) " +
                "VALUES (?, ?, ?, ?, ?)",
            gasolineraId, tipo, litros, precioPorLitro, fecha
        )

    private fun ejecutar(c: SQLiteConnection, sql: String, vararg parametros: Any?) {
        c.prepare(sql).use { sentencia ->
            parametros.forEachIndexed { i, valor ->
                val indice = i + 1
                when (valor) {
                    null -> sentencia.bindNull(indice)
                    is Int -> sentencia.bindLong(indice, valor.toLong())
                    is Double -> sentencia.bindDouble(indice, valor)
                    is Boolean -> sentencia.bindBoolean(indice, valor)
                    is String -> sentencia.bindText(indice, valor)
                    is Enum<*> -> sentencia.bindText(indice, valor.name)
                    is LocalDateTime -> sentencia.bindLong(indice, Convertidores.fechaALong(valor))
                    else -> error("Tipo no soportado: ${valor::class}")
                }
            }
            sentencia.step()
        }
    }
}
