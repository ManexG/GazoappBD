
package com.example.gazoapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.gazoapp.logic.Costos
import com.example.gazoapp.logic.CriterioRecomendacion
import com.example.gazoapp.logic.Estadisticas
import com.example.gazoapp.logic.Recomendador
import com.example.gazoapp.logic.ResultadoExtremo
import com.example.gazoapp.logic.Tiempo
import com.example.gazoapp.logic.Validaciones
import com.example.gazoapp.model.NivelSaturacion
import com.example.gazoapp.model.TipoCombustible
import com.example.gazoapp.ui.components.CampoNumerico
import com.example.gazoapp.ui.components.EstadoVacio
import java.time.format.DateTimeFormatter

private fun textoExtremo(resultado: ResultadoExtremo?): String {
    if (resultado == null) return "Sin datos"
    val nombres = resultado.estaciones.joinToString(", ") { it.nombre }
    return "$%.2f ($nombres)".format(resultado.valor)
}

private fun textoPromedio(promedio: Double?): String =
    if (promedio == null) "Sin datos" else "$%.2f".format(promedio)

/** Panel estadístico (RF-12): totales, mín/máx/promedio por combustible y mejor evaluada. */
@Composable
fun PantallaInicio(
    viewModel: GazoViewModel,
    onNavegar: (Pantalla) -> Unit
) {
    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val evaluaciones by viewModel.evaluaciones.collectAsStateWithLifecycle()
    val activas = gasolineras.count { it.activa }
    val mejorEvaluada = Estadisticas.estacionMejorEvaluada(gasolineras, evaluaciones)
    val promedioMejorEvaluada = mejorEvaluada?.let {
        Estadisticas.promedioEvaluacionesDeEstacion(it.id, evaluaciones)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Bienvenido a GazoSmart",
            style = MaterialTheme.typography.headlineMedium
        )

        Text(
            "Compara precios, atención y tiempos de espera " +
                    "para elegir una gasolinera."
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "Gasolineras registradas",
                    style = MaterialTheme.typography.titleMedium
                )
                Text("${gasolineras.size} en total, $activas activas")
            }
        }

        TipoCombustible.entries.forEach { tipo ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(tipo.etiqueta, style = MaterialTheme.typography.titleMedium)
                    Text("Mínimo: ${textoExtremo(Estadisticas.precioMinimo(gasolineras, tipo))}")
                    Text("Máximo: ${textoExtremo(Estadisticas.precioMaximo(gasolineras, tipo))}")
                    Text("Promedio: ${textoPromedio(Estadisticas.precioPromedio(gasolineras, tipo))}")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Estación mejor evaluada", style = MaterialTheme.typography.titleMedium)
                if (mejorEvaluada != null && promedioMejorEvaluada != null) {
                    Text(mejorEvaluada.nombre)
                    Text("Promedio de evaluación: %.2f sobre 5".format(promedioMejorEvaluada))
                } else {
                    Text("Sin datos suficientes")
                }
            }
        }

        Text("Accesos rápidos", style = MaterialTheme.typography.titleMedium)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onNavegar(Pantalla.CATALOGO) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Ver catálogo de gasolineras") }

            OutlinedButton(
                onClick = { onNavegar(Pantalla.COMPARADOR) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Comparar precios") }

            OutlinedButton(
                onClick = { onNavegar(Pantalla.CALCULADORA) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Calcular costo de carga") }

            OutlinedButton(
                onClick = { onNavegar(Pantalla.RECOMENDACIONES) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Pedir una recomendación") }
        }
    }
}


/** Comparador de precios (RF-06): orden ascendente, extremos y empates, excluyendo inactivas/sin precio. */
@Composable
fun PantallaComparador(viewModel: GazoViewModel) {
    var tipoSeleccionado by remember { mutableStateOf(TipoCombustible.REGULAR) }

    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val minimo = Estadisticas.precioMinimo(gasolineras, tipoSeleccionado)
    val maximo = Estadisticas.precioMaximo(gasolineras, tipoSeleccionado)
    val elegibles = gasolineras
        .filter { it.activa && it.precioPorTipo(tipoSeleccionado) != null }
        .sortedBy { it.precioPorTipo(tipoSeleccionado) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Comparador de precios", style = MaterialTheme.typography.headlineSmall)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipoCombustible.entries.forEach { tipo ->
                FilterChip(
                    selected = tipo == tipoSeleccionado,
                    onClick = { tipoSeleccionado = tipo },
                    label = { Text(tipo.etiqueta) }
                )
            }
        }

        if (elegibles.isEmpty()) {
            EstadoVacio("No hay estaciones activas con precio de ${tipoSeleccionado.etiqueta} disponible")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(elegibles) { gasolinera ->
                    val precio = gasolinera.precioPorTipo(tipoSeleccionado)!!
                    val esMinimo = minimo?.estaciones?.contains(gasolinera) == true
                    val esMaximo = maximo?.estaciones?.contains(gasolinera) == true

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(gasolinera.nombre, style = MaterialTheme.typography.titleMedium)
                                Text("$%.2f".format(precio), style = MaterialTheme.typography.titleMedium)
                            }
                            Text(gasolinera.municipio)
                            if (esMinimo) {
                                Text("Precio mínimo", color = MaterialTheme.colorScheme.primary)
                            }
                            if (esMaximo) {
                                Text("Precio máximo", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

private val formateadorFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

private fun textoConteoEvaluaciones(cantidad: Int): String =
    if (cantidad == 1) "1 evaluación" else "$cantidad evaluaciones"

private sealed class VistaServicio {
    data object Lista : VistaServicio()
    data class Detalle(val gasolineraId: Int) : VistaServicio()
    data class Formulario(val gasolineraId: Int) : VistaServicio()
}

/** Evaluaciones de servicio (RF-07): lista de estaciones -> detalle con evaluaciones -> formulario 1-5. */
@Composable
fun PantallaServicio(viewModel: GazoViewModel) {
    var vista by remember { mutableStateOf<VistaServicio>(VistaServicio.Lista) }

    // Botón/gesto nativo de retroceso: retrocede un nivel (Formulario -> Detalle
    // -> Lista) en vez de salir de la pantalla; en Lista no se intercepta.
    BackHandler(enabled = vista !is VistaServicio.Lista) {
        vista = when (val vistaActual = vista) {
            is VistaServicio.Formulario -> VistaServicio.Detalle(vistaActual.gasolineraId)
            is VistaServicio.Detalle -> VistaServicio.Lista
            VistaServicio.Lista -> VistaServicio.Lista
        }
    }

    when (val vistaActual = vista) {
        is VistaServicio.Lista -> ListaEstacionesServicio(
            viewModel = viewModel,
            onSeleccionar = { gasolineraId -> vista = VistaServicio.Detalle(gasolineraId) }
        )

        is VistaServicio.Detalle -> DetalleServicioEstacion(
            viewModel = viewModel,
            gasolineraId = vistaActual.gasolineraId,
            onAgregarEvaluacion = { vista = VistaServicio.Formulario(vistaActual.gasolineraId) },
            onVolver = { vista = VistaServicio.Lista }
        )

        is VistaServicio.Formulario -> FormularioEvaluacionServicio(
            viewModel = viewModel,
            gasolineraId = vistaActual.gasolineraId,
            onGuardado = { vista = VistaServicio.Detalle(vistaActual.gasolineraId) },
            onCancelar = { vista = VistaServicio.Detalle(vistaActual.gasolineraId) }
        )
    }
}

@Composable
private fun ListaEstacionesServicio(
    viewModel: GazoViewModel,
    onSeleccionar: (Int) -> Unit
) {
    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val evaluaciones by viewModel.evaluaciones.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Evaluaciones de servicio", style = MaterialTheme.typography.headlineSmall)

        if (gasolineras.isEmpty()) {
            EstadoVacio("No hay gasolineras registradas todavía")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(gasolineras) { gasolinera ->
                    val evaluacionesEstacion = evaluaciones.filter { it.gasolineraId == gasolinera.id }
                    val promedio = Estadisticas.promedioEvaluaciones(evaluacionesEstacion)

                    Card(
                        onClick = { onSeleccionar(gasolinera.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(gasolinera.nombre, style = MaterialTheme.typography.titleMedium)
                            Text(gasolinera.municipio)
                            if (promedio != null) {
                                Text("Promedio: %.2f sobre 5 (${textoConteoEvaluaciones(evaluacionesEstacion.size)})".format(promedio))
                            } else {
                                Text("Sin evaluaciones")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetalleServicioEstacion(
    viewModel: GazoViewModel,
    gasolineraId: Int,
    onAgregarEvaluacion: () -> Unit,
    onVolver: () -> Unit
) {
    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val evaluacionesTodas by viewModel.evaluaciones.collectAsStateWithLifecycle()
    val estacion = gasolineras.find { it.id == gasolineraId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) { Text("←", style = MaterialTheme.typography.headlineSmall) }
            Text(estacion?.nombre ?: "Estación", style = MaterialTheme.typography.headlineSmall)
        }

        if (estacion == null) {
            EstadoVacio("Estación no encontrada")
        } else {
            val evaluaciones = evaluacionesTodas
                .filter { it.gasolineraId == gasolineraId }
            val promedio = Estadisticas.promedioEvaluaciones(evaluaciones)

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Resumen", style = MaterialTheme.typography.titleMedium)
                    if (promedio != null) {
                        Text("Promedio general: %.2f sobre 5 (${textoConteoEvaluaciones(evaluaciones.size)})".format(promedio))
                    } else {
                        Text("Sin evaluaciones")
                    }
                }
            }

            Button(onClick = onAgregarEvaluacion, modifier = Modifier.fillMaxWidth()) {
                Text("Agregar evaluación")
            }

            evaluaciones.sortedByDescending { it.fecha }.forEach { evaluacion ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            "Calificación: %.2f".format(evaluacion.calificacion),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text("Atención ${evaluacion.atencion} · Limpieza ${evaluacion.limpieza} · Rapidez ${evaluacion.rapidez}")
                        evaluacion.comentario?.let { Text(it) }
                        Text(
                            evaluacion.fecha.format(formateadorFecha),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormularioEvaluacionServicio(
    viewModel: GazoViewModel,
    gasolineraId: Int,
    onGuardado: () -> Unit,
    onCancelar: () -> Unit
) {
    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val guardando by viewModel.guardando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val estacion = gasolineras.find { it.id == gasolineraId }

    var atencionTexto by remember { mutableStateOf("") }
    var limpiezaTexto by remember { mutableStateOf("") }
    var rapidezTexto by remember { mutableStateOf("") }
    var comentario by remember { mutableStateOf("") }
    var errores by remember { mutableStateOf<List<String>>(emptyList()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancelar) { Text("←", style = MaterialTheme.typography.headlineSmall) }
            Text(
                "Nueva evaluación" + (estacion?.let { " · ${it.nombre}" } ?: ""),
                style = MaterialTheme.typography.headlineSmall
            )
        }

        if (estacion == null) {
            EstadoVacio("Estación no encontrada")
        } else {
            CampoNumerico(atencionTexto, { atencionTexto = it }, "Atención (1-5)")
            CampoNumerico(limpiezaTexto, { limpiezaTexto = it }, "Limpieza (1-5)")
            CampoNumerico(rapidezTexto, { rapidezTexto = it }, "Rapidez (1-5)")

            OutlinedTextField(
                value = comentario,
                onValueChange = { comentario = it },
                label = { Text("Comentario (opcional)") },
                modifier = Modifier.fillMaxWidth()
            )

            errores.forEach { mensaje ->
                Text(mensaje, color = MaterialTheme.colorScheme.error)
            }
            error?.let { mensaje ->
                Text(mensaje, color = MaterialTheme.colorScheme.error)
            }

            Button(
                enabled = !guardando,
                onClick = {
                    val atencion = atencionTexto.toIntOrNull()
                    val limpieza = limpiezaTexto.toIntOrNull()
                    val rapidez = rapidezTexto.toIntOrNull()

                    val mensajes = mutableListOf<String>()
                    if (atencion == null || limpieza == null || rapidez == null) {
                        mensajes += "Completa atención, limpieza y rapidez con un número"
                    } else {
                        mensajes += Validaciones.validarEvaluacion(atencion, limpieza, rapidez)
                    }

                    if (mensajes.isEmpty() && atencion != null && limpieza != null && rapidez != null) {
                        val trabajo = viewModel.agregarEvaluacion(
                            gasolineraId = estacion.id,
                            atencion = atencion,
                            limpieza = limpieza,
                            rapidez = rapidez,
                            comentario = comentario.ifBlank { null }
                        )
                        trabajo.invokeOnCompletion {
                            if (viewModel.error.value == null) onGuardado()
                        }
                    } else {
                        errores = mensajes
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (guardando) "Guardando..." else "Guardar evaluación") }
        }
    }
}

@Composable
fun PantallaSaturacion(viewModel: GazoViewModel) {
    var vista by remember { mutableStateOf<VistaSaturacion>(VistaSaturacion.Lista) }

    // Botón/gesto nativo de retroceso: retrocede un nivel (Formulario -> Detalle
    // -> Lista) en vez de salir de la pantalla; en Lista no se intercepta.
    BackHandler(enabled = vista !is VistaSaturacion.Lista) {
        vista = when (val vistaActual = vista) {
            is VistaSaturacion.Formulario -> VistaSaturacion.Detalle(vistaActual.gasolineraId)
            is VistaSaturacion.Detalle -> VistaSaturacion.Lista
            VistaSaturacion.Lista -> VistaSaturacion.Lista
        }
    }

    when (val vistaActual = vista) {
        is VistaSaturacion.Lista -> ListaEstacionesSaturacion(
            viewModel = viewModel,
            onSeleccionar = { gasolineraId -> vista = VistaSaturacion.Detalle(gasolineraId) }
        )

        is VistaSaturacion.Detalle -> DetalleSaturacionEstacion(
            viewModel = viewModel,
            gasolineraId = vistaActual.gasolineraId,
            onAgregarReporte = { vista = VistaSaturacion.Formulario(vistaActual.gasolineraId) },
            onVolver = { vista = VistaSaturacion.Lista }
        )

        is VistaSaturacion.Formulario -> FormularioReporteSaturacion(
            viewModel = viewModel,
            gasolineraId = vistaActual.gasolineraId,
            onGuardado = { vista = VistaSaturacion.Detalle(vistaActual.gasolineraId) },
            onCancelar = { vista = VistaSaturacion.Detalle(vistaActual.gasolineraId) }
        )
    }
}

private sealed class VistaSaturacion {
    data object Lista : VistaSaturacion()
    data class Detalle(val gasolineraId: Int) : VistaSaturacion()
    data class Formulario(val gasolineraId: Int) : VistaSaturacion()
}

private fun colorNivelSaturacion(nivel: NivelSaturacion): Color = when (nivel) {
    NivelSaturacion.BAJA -> Color(0xFF2E7D32)
    NivelSaturacion.MEDIA -> Color(0xFFF9A825)
    NivelSaturacion.ALTA -> Color(0xFFC62828)
}

@Composable
private fun ListaEstacionesSaturacion(
    viewModel: GazoViewModel,
    onSeleccionar: (Int) -> Unit
) {
    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val reportes by viewModel.reportes.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Reportes de saturación", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Reporte manual, no en vivo: revisa la antigüedad antes de confiar en el nivel.",
            style = MaterialTheme.typography.bodySmall
        )

        if (gasolineras.isEmpty()) {
            EstadoVacio("No hay gasolineras registradas todavía")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(gasolineras) { gasolinera ->
                    val ultimoReporte = reportes
                        .filter { it.gasolineraId == gasolinera.id }
                        .maxByOrNull { it.fechaHora }

                    Card(
                        onClick = { onSeleccionar(gasolinera.id) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(gasolinera.nombre, style = MaterialTheme.typography.titleMedium)
                            Text(gasolinera.municipio)
                            if (ultimoReporte != null) {
                                Text(
                                    "${ultimoReporte.nivel.etiqueta} · ${Tiempo.descripcionAntiguedad(ultimoReporte.fechaHora)}",
                                    color = colorNivelSaturacion(ultimoReporte.nivel)
                                )
                            } else {
                                Text("Sin reportes")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetalleSaturacionEstacion(
    viewModel: GazoViewModel,
    gasolineraId: Int,
    onAgregarReporte: () -> Unit,
    onVolver: () -> Unit
) {
    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val todosLosReportes by viewModel.reportes.collectAsStateWithLifecycle()
    val estacion = gasolineras.find { it.id == gasolineraId }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) { Text("←", style = MaterialTheme.typography.headlineSmall) }
            Text(estacion?.nombre ?: "Estación", style = MaterialTheme.typography.headlineSmall)
        }

        if (estacion == null) {
            EstadoVacio("Estación no encontrada")
        } else {
            val reportes = todosLosReportes
                .filter { it.gasolineraId == gasolineraId }
                .sortedByDescending { it.fechaHora }
            val ultimo = reportes.firstOrNull()

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Estado más reciente", style = MaterialTheme.typography.titleMedium)
                    if (ultimo != null) {
                        Text(
                            "${ultimo.nivel.etiqueta} · ${ultimo.vehiculosEnEspera} vehículos · ${ultimo.esperaMinutos} min de espera",
                            color = colorNivelSaturacion(ultimo.nivel)
                        )
                        Text(
                            Tiempo.descripcionAntiguedad(ultimo.fechaHora),
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        Text("Sin reportes")
                    }
                    Text(
                        "Reporte manual, no en vivo: un reporte antiguo no representa el estado actual.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(onClick = onAgregarReporte, modifier = Modifier.fillMaxWidth()) {
                Text("Agregar reporte")
            }

            reportes.forEach { reporte ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            reporte.nivel.etiqueta,
                            style = MaterialTheme.typography.titleMedium,
                            color = colorNivelSaturacion(reporte.nivel)
                        )
                        Text("${reporte.vehiculosEnEspera} vehículos en espera · ${reporte.esperaMinutos} min")
                        Text(
                            "${reporte.fechaHora.format(formateadorFecha)} (${Tiempo.descripcionAntiguedad(reporte.fechaHora)})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormularioReporteSaturacion(
    viewModel: GazoViewModel,
    gasolineraId: Int,
    onGuardado: () -> Unit,
    onCancelar: () -> Unit
) {
    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val guardando by viewModel.guardando.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val estacion = gasolineras.find { it.id == gasolineraId }

    var vehiculosTexto by remember { mutableStateOf("") }
    var esperaTexto by remember { mutableStateOf("") }
    var errores by remember { mutableStateOf<List<String>>(emptyList()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancelar) { Text("←", style = MaterialTheme.typography.headlineSmall) }
            Text(
                "Nuevo reporte" + (estacion?.let { " · ${it.nombre}" } ?: ""),
                style = MaterialTheme.typography.headlineSmall
            )
        }

        if (estacion == null) {
            EstadoVacio("Estación no encontrada")
        } else {
            CampoNumerico(vehiculosTexto, { vehiculosTexto = it }, "Vehículos en espera")
            CampoNumerico(esperaTexto, { esperaTexto = it }, "Espera estimada (min)")

            errores.forEach { mensaje ->
                Text(mensaje, color = MaterialTheme.colorScheme.error)
            }
            error?.let { mensaje ->
                Text(mensaje, color = MaterialTheme.colorScheme.error)
            }

            Button(
                enabled = !guardando,
                onClick = {
                    val vehiculos = vehiculosTexto.toIntOrNull()
                    val espera = esperaTexto.toIntOrNull()

                    val mensajes = mutableListOf<String>()
                    if (vehiculos == null || espera == null) {
                        mensajes += "Completa vehículos en espera y espera estimada con un número"
                    } else {
                        mensajes += Validaciones.validarReporteSaturacion(vehiculos, espera)
                    }

                    if (mensajes.isEmpty() && vehiculos != null && espera != null) {
                        val trabajo = viewModel.agregarReporteSaturacion(
                            gasolineraId = estacion.id,
                            vehiculosEnEspera = vehiculos,
                            esperaMinutos = espera
                        )
                        trabajo.invokeOnCompletion {
                            if (viewModel.error.value == null) onGuardado()
                        }
                    } else {
                        errores = mensajes
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (guardando) "Guardando..." else "Guardar reporte") }
        }
    }
}

@Composable
fun PantallaCalculadora(viewModel: GazoViewModel) {
    var modo by remember { mutableStateOf(ModoCalculadora.CARGA_SIMPLE) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Calculadora", style = MaterialTheme.typography.headlineSmall)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = modo == ModoCalculadora.CARGA_SIMPLE,
                onClick = { modo = ModoCalculadora.CARGA_SIMPLE },
                label = { Text("Carga simple") }
            )
            FilterChip(
                selected = modo == ModoCalculadora.COMPARADOR_DESVIOS,
                onClick = { modo = ModoCalculadora.COMPARADOR_DESVIOS },
                label = { Text("Comparador de desvíos") }
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            when (modo) {
                ModoCalculadora.CARGA_SIMPLE -> CalculadoraCargaSimple()
                ModoCalculadora.COMPARADOR_DESVIOS -> ComparadorDesvios(viewModel)
            }
        }
    }
}

private enum class ModoCalculadora { CARGA_SIMPLE, COMPARADOR_DESVIOS }

/** RF-09: litros x precio por litro. */
@Composable
private fun CalculadoraCargaSimple() {
    var litrosTexto by remember { mutableStateOf("") }
    var precioTexto by remember { mutableStateOf("") }

    val litros = litrosTexto.toDoubleOrNull()
    val precio = precioTexto.toDoubleOrNull()
    val costo = if (litros != null && litros > 0 && precio != null && precio > 0) {
        Costos.costoCarga(litros, precio)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CampoNumerico(litrosTexto, { litrosTexto = it }, "Litros")
        CampoNumerico(precioTexto, { precioTexto = it }, "Precio por litro (MXN)")

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Costo de la carga", style = MaterialTheme.typography.titleMedium)
                if (costo != null) {
                    Text("$%.2f MXN".format(costo), style = MaterialTheme.typography.headlineSmall)
                } else {
                    Text("Ingresa litros y precio válidos (mayores a cero).")
                }
            }
        }
    }
}

/** RF-10: comparador de desvíos ordenado por costo total, excluyendo inactivas/sin precio. */
@Composable
private fun ComparadorDesvios(viewModel: GazoViewModel) {
    var tipoSeleccionado by remember { mutableStateOf(TipoCombustible.REGULAR) }
    var litrosTexto by remember { mutableStateOf("") }
    var rendimientoTexto by remember { mutableStateOf("") }

    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val litros = litrosTexto.toDoubleOrNull()
    val rendimiento = rendimientoTexto.toDoubleOrNull()
    val resultados = if (litros != null && litros > 0 && rendimiento != null && rendimiento > 0) {
        Costos.compararEstaciones(gasolineras, tipoSeleccionado, litros, rendimiento)
    } else null

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TipoCombustible.entries.forEach { tipo ->
                FilterChip(
                    selected = tipo == tipoSeleccionado,
                    onClick = { tipoSeleccionado = tipo },
                    label = { Text(tipo.etiqueta) }
                )
            }
        }

        CampoNumerico(litrosTexto, { litrosTexto = it }, "Litros necesarios")
        CampoNumerico(rendimientoTexto, { rendimientoTexto = it }, "Rendimiento (km/L)")

        Text(
            "Supuesto: el desvío se recorre de ida y vuelta, el rendimiento es constante y " +
                    "se usa el precio de la propia estación. No se consideran desgaste, peajes ni valor del tiempo.",
            style = MaterialTheme.typography.bodySmall
        )

        when {
            resultados == null -> EstadoVacio("Ingresa litros y rendimiento válidos (mayores a cero).")
            resultados.isEmpty() -> EstadoVacio("No hay estaciones activas con precio de ${tipoSeleccionado.etiqueta} disponible")
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(resultados) { resultado ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(resultado.gasolinera.nombre, style = MaterialTheme.typography.titleMedium)
                                Text("$%.2f".format(resultado.costoTotal), style = MaterialTheme.typography.titleMedium)
                            }
                            Text("Carga: $%.2f · Desvío: $%.2f".format(resultado.costoCarga, resultado.costoExtraDesvio))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PantallaRecomendaciones(viewModel: GazoViewModel) {
    var criterio by remember { mutableStateOf(CriterioRecomendacion.MENOR_PRECIO) }
    var tipoSeleccionado by remember { mutableStateOf(TipoCombustible.REGULAR) }
    var litrosTexto by remember { mutableStateOf("") }
    var rendimientoTexto by remember { mutableStateOf("") }

    val necesitaTipo = criterio == CriterioRecomendacion.MENOR_PRECIO || criterio == CriterioRecomendacion.MENOR_COSTO_ESTIMADO
    val necesitaCosto = criterio == CriterioRecomendacion.MENOR_COSTO_ESTIMADO

    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val evaluaciones by viewModel.evaluaciones.collectAsStateWithLifecycle()
    val reportes by viewModel.reportes.collectAsStateWithLifecycle()

    val recomendacion = Recomendador.recomendar(
        criterio = criterio,
        gasolineras = gasolineras,
        evaluaciones = evaluaciones,
        reportes = reportes,
        tipo = if (necesitaTipo) tipoSeleccionado else null,
        litrosNecesarios = litrosTexto.toDoubleOrNull(),
        rendimientoKmPorLitro = rendimientoTexto.toDoubleOrNull()
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Recomendaciones", style = MaterialTheme.typography.headlineSmall)

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CriterioRecomendacion.entries.forEach { opcion ->
                FilterChip(
                    selected = opcion == criterio,
                    onClick = { criterio = opcion },
                    label = { Text(textoCriterio(opcion)) }
                )
            }
        }

        if (necesitaTipo) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TipoCombustible.entries.forEach { tipo ->
                    FilterChip(
                        selected = tipo == tipoSeleccionado,
                        onClick = { tipoSeleccionado = tipo },
                        label = { Text(tipo.etiqueta) }
                    )
                }
            }
        }

        if (necesitaCosto) {
            CampoNumerico(litrosTexto, { litrosTexto = it }, "Litros necesarios")
            CampoNumerico(rendimientoTexto, { rendimientoTexto = it }, "Rendimiento (km/L)")
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Resultado", style = MaterialTheme.typography.titleMedium)
                if (recomendacion != null) {
                    Text(recomendacion.gasolinera.nombre, style = MaterialTheme.typography.headlineSmall)
                    Text(recomendacion.explicacion)
                } else {
                    Text("Datos insuficientes para esta recomendación.")
                }
            }
        }
    }
}

private fun textoCriterio(criterio: CriterioRecomendacion): String = when (criterio) {
    CriterioRecomendacion.MENOR_PRECIO -> "Menor precio"
    CriterioRecomendacion.MENOR_COSTO_ESTIMADO -> "Menor costo estimado"
    CriterioRecomendacion.MEJOR_ATENCION -> "Mejor atención"
    CriterioRecomendacion.MENOR_ESPERA -> "Menor espera"
}

@Composable
fun PantallaEnConstruccion(
    titulo: String,
    descripcion: String
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            titulo,
            style = MaterialTheme.typography.headlineSmall
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(descripcion)

                Spacer(Modifier.height(12.dp))

                Text(
                    "Módulo en desarrollo",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
