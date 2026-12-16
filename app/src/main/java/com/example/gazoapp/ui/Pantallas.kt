
package com.example.gazoapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import com.example.gazoapp.logic.Tiempo
import com.example.gazoapp.logic.Validaciones
import com.example.gazoapp.model.NivelSaturacion
import com.example.gazoapp.model.TipoCombustible
import com.example.gazoapp.ui.components.CampoNumerico
import com.example.gazoapp.ui.components.EstadoVacio
import java.time.format.DateTimeFormatter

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
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "LA OPINIÓN DE TODOS CUENTA",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )



            Text(
                "Consulta las experiencias de otros usuarios y comparte la tuya.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Estaciones registradas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Text(
                        "${evaluaciones.size} evaluaciones realizadas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Text(
                    "${gasolineras.size}",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        if (gasolineras.isEmpty()) {
            EstadoVacio("No hay gasolineras registradas todavía")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(gasolineras) { gasolinera ->
                    val evaluacionesEstacion =
                        evaluaciones.filter { it.gasolineraId == gasolinera.id }

                    val promedio =
                        Estadisticas.promedioEvaluaciones(evaluacionesEstacion)

                    Card(
                        onClick = { onSeleccionar(gasolinera.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 2.dp
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    modifier = Modifier.size(46.dp),
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "⛽",
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        gasolinera.nombre,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Text(
                                        gasolinera.municipio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            if (promedio != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            "Calificación promedio",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Text(
                                            "★ %.2f / 5".format(promedio),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Text(
                                        textoConteoEvaluaciones(
                                            evaluacionesEstacion.size
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Text(
                                    "☆  Aún no hay evaluaciones",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Ver evaluaciones  →",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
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
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
            )
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(onClick = onVolver) {
                Text("←", style = MaterialTheme.typography.headlineSmall)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "DETALLE DE ESTACIÓN",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
                Text(
                    estacion?.nombre ?: "Estación",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (estacion == null) {
            EstadoVacio("Estación no encontrada")
        } else {
            val evaluaciones = evaluacionesTodas
                .filter { it.gasolineraId == gasolineraId }
            val promedio = Estadisticas.promedioEvaluaciones(evaluaciones)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Resumen de servicio",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    if (promedio != null) {
                        Text(
                            "★ %.2f / 5".format(promedio),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Text(
                            textoConteoEvaluaciones(evaluaciones.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    } else {
                        Text(
                            "☆",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Text(
                            "Esta estación todavía no tiene evaluaciones.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Text(
                            "¡Sé la primera persona en compartir tu experiencia!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Button(
                onClick = onAgregarEvaluacion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Text(
                    "＋  Agregar evaluación",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }

            if (evaluaciones.isNotEmpty()) {
                Text(
                    "Opiniones de usuarios",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                evaluaciones.sortedByDescending { it.fecha }.forEach { evaluacion ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 2.dp
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "★  %.2f / 5".format(evaluacion.calificacion),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            Text(
                                "Atención ${evaluacion.atencion} · Limpieza ${evaluacion.limpieza} · Rapidez ${evaluacion.rapidez}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            evaluacion.comentario?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Text(
                                evaluacion.fecha.format(formateadorFecha),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onCancelar) {
                Text("←", style = MaterialTheme.typography.headlineSmall)
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "COMPARTE TU EXPERIENCIA",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
                Text(
                    "Nueva evaluación",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }
        }

        if (estacion == null) {
            EstadoVacio("Estación no encontrada")
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Estás evaluando",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        estacion.nombre,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Califica cada aspecto del servicio del 1 al 5.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        "Califica el servicio",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )

                    Text(
                        "Atención",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )
                    CampoNumerico(
                        atencionTexto,
                        { atencionTexto = it },
                        "Atención (1-5)"
                    )

                    HorizontalDivider()

                    Text(
                        "Limpieza",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )
                    CampoNumerico(
                        limpiezaTexto,
                        { limpiezaTexto = it },
                        "Limpieza (1-5)"
                    )

                    HorizontalDivider()

                    Text(
                        "Rapidez",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )
                    CampoNumerico(
                        rapidezTexto,
                        { rapidezTexto = it },
                        "Rapidez (1-5)"
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Comentario",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                    Text(
                        "Cuéntanos algo más sobre tu experiencia (opcional).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = comentario,
                        onValueChange = { comentario = it },
                        label = { Text("Escribe tu comentario") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3
                    )
                }
            }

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
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Text(
                    if (guardando) "Guardando..." else "Guardar evaluación",
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )
            }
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
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Encabezado
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                "MONITOREO DE ESTACIONES",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )

            Text(
                "Reportes de saturación",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                "Consulta los reportes de vehículos en espera y tiempos estimados de cada estación.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Resumen de estaciones
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        "Estaciones registradas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Text(
                        "Reportes manuales de saturación",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(
                            alpha = 0.75f
                        )
                    )
                }

                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                ) {
                    Text(
                        "${gasolineras.size}",
                        modifier = Modifier.padding(
                            horizontal = 17.dp,
                            vertical = 7.dp
                        ),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        if (gasolineras.isEmpty()) {
            EstadoVacio("No hay gasolineras registradas todavía")
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(13.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(gasolineras) { gasolinera ->

                    val ultimoReporte = reportes
                        .filter { it.gasolineraId == gasolinera.id }
                        .maxByOrNull { it.fechaHora }

                    Card(
                        onClick = { onSeleccionar(gasolinera.id) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(
                            defaultElevation = 2.dp
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

                            // Información de la estación
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "⛽",
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        gasolinera.nombre,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Text(
                                        gasolinera.municipio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Text(
                                    "›",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(
                                    alpha = 0.7f
                                )
                            )

                            // Estado del reporte
                            if (ultimoReporte != null) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    color = colorNivelSaturacion(ultimoReporte.nivel)
                                        .copy(alpha = 0.12f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(13.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            "Nivel de saturación",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Text(
                                            ultimoReporte.nivel.etiqueta,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                            color = colorNivelSaturacion(ultimoReporte.nivel)
                                        )

                                        Text(
                                            Tiempo.descripcionAntiguedad(
                                                ultimoReporte.fechaHora
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                        alpha = 0.75f
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                                    ) {
                                        Text(
                                            "ℹ️",
                                            style = MaterialTheme.typography.titleMedium
                                        )

                                        Text(
                                            "Sin reportes registrados",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Aviso informativo
        Text(
            "Los reportes son manuales, no representan información en tiempo real.",
            modifier = Modifier.padding(horizontal = 2.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) { Text("←", style = MaterialTheme.typography.headlineSmall) }
            Text(
                estacion?.nombre ?: "Estación",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
        }

        if (estacion == null) {
            EstadoVacio("Estación no encontrada")
        } else {
            val reportes = todosLosReportes
                .filter { it.gasolineraId == gasolineraId }
                .sortedByDescending { it.fechaHora }
            val ultimo = reportes.firstOrNull()

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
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
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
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
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f))
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancelar) { Text("←", style = MaterialTheme.typography.headlineSmall) }
            Text(
                "Nuevo reporte" + (estacion?.let { " · ${it.nombre}" } ?: ""),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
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
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                "HERRAMIENTAS DE AHORRO",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )


            Text(
                "Calcula el costo de tu carga o compara los desvíos entre estaciones.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Selecciona una herramienta",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        modifier = Modifier.weight(1f),
                        selected = modo == ModoCalculadora.CARGA_SIMPLE,
                        onClick = { modo = ModoCalculadora.CARGA_SIMPLE },
                        label = {
                            Text(
                                "Carga simple",
                                maxLines = 1
                            )
                        }
                    )

                    FilterChip(
                        modifier = Modifier.weight(1f),
                        selected = modo == ModoCalculadora.COMPARADOR_DESVIOS,
                        onClick = { modo = ModoCalculadora.COMPARADOR_DESVIOS },
                        label = {
                            Text(
                                "Comparar desvíos",
                                maxLines = 1
                            )
                        }
                    )
                }
            }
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        "Calcula tu carga",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        "Ingresa los litros y el precio por litro para conocer cuánto pagarás.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Cantidad de combustible",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )

                    CampoNumerico(
                        litrosTexto,
                        { litrosTexto = it },
                        "Litros"
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Precio del combustible",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )

                    CampoNumerico(
                        precioTexto,
                        { precioTexto = it },
                        "Precio por litro (MXN)"
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = if (costo != null)
                    MaterialTheme.colorScheme.primaryContainer
                else
                    MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "COSTO DE LA CARGA",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = if (costo != null)
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else
                        MaterialTheme.colorScheme.onSecondaryContainer
                )

                if (costo != null) {
                    Text(
                        "$%.2f MXN".format(costo),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Text(
                        "Costo calculado con los datos ingresados.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    Text(
                        "Aún no hay un resultado",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    Text(
                        "Ingresa litros y precio válidos (mayores a cero).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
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
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Selección del combustible
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Tipo de combustible",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TipoCombustible.entries.forEach { tipo ->
                        FilterChip(
                            selected = tipo == tipoSeleccionado,
                            onClick = { tipoSeleccionado = tipo },
                            label = { Text(tipo.etiqueta) }
                        )
                    }
                }
            }
        }

        // Datos del recorrido
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Datos del recorrido",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )

                Text(
                    "Indica cuánto combustible necesitas y el rendimiento de tu vehículo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Combustible necesario",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )
                    CampoNumerico(
                        litrosTexto,
                        { litrosTexto = it },
                        "Litros necesarios"
                    )
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Rendimiento del vehículo",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )
                    CampoNumerico(
                        rendimientoTexto,
                        { rendimientoTexto = it },
                        "Rendimiento (km/L)"
                    )
                }
            }
        }

        // Información sobre el cálculo
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "ⓘ  Consideraciones del cálculo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )

                Text(
                    "Supuesto: el desvío se recorre de ida y vuelta, el rendimiento es constante y " +
                            "se usa el precio de la propia estación. No se consideran desgaste, peajes ni valor del tiempo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        // Resultados
        when {
            resultados == null -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Esperando datos",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        Text(
                            "Ingresa litros y rendimiento válidos (mayores a cero).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            resultados.isEmpty() -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Sin resultados disponibles",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        Text(
                            "No hay estaciones activas con precio de ${tipoSeleccionado.etiqueta} disponible.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            else -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Resultados de comparación",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )

                    resultados.forEach { resultado ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(
                                defaultElevation = 2.dp
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    resultado.gasolinera.nombre,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            "Costo de carga",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "$%.2f".format(resultado.costoCarga),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "Costo del desvío",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            "$%.2f".format(resultado.costoExtraDesvio),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Costo total",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            "$%.2f".format(resultado.costoTotal),
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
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
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
            )
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "ENCUENTRA TU MEJOR OPCIÓN",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )


            Text(
                "Elige qué es lo más importante para ti y encuentra la estación adecuada.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "¿Qué estás buscando?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                )

                CriterioRecomendacion.entries.chunked(2).forEach { fila ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        fila.forEach { opcion ->
                            FilterChip(
                                modifier = Modifier.weight(1f),
                                selected = opcion == criterio,
                                onClick = { criterio = opcion },
                                label = {
                                    Text(
                                        textoCriterio(opcion),
                                        maxLines = 2,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            )
                        }

                        if (fila.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (necesitaTipo) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Tipo de combustible",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TipoCombustible.entries.forEach { tipo ->
                            FilterChip(
                                modifier = Modifier.weight(1f),
                                selected = tipo == tipoSeleccionado,
                                onClick = { tipoSeleccionado = tipo },
                                label = {
                                    Text(
                                        tipo.etiqueta,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        if (necesitaCosto) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Datos de tu recorrido",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )

                    CampoNumerico(
                        litrosTexto,
                        { litrosTexto = it },
                        "Litros necesarios"
                    )

                    CampoNumerico(
                        rendimientoTexto,
                        { rendimientoTexto = it },
                        "Rendimiento (km/L)"
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = if (recomendacion != null) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surface
                }
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (recomendacion != null) "🏆" else "🔎",
                    style = MaterialTheme.typography.displaySmall
                )

                Text(
                    if (recomendacion != null) {
                        "Tu mejor opción"
                    } else {
                        "Resultado"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = if (recomendacion != null) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )

                if (recomendacion != null) {
                    Text(
                        recomendacion.gasolinera.nombre,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(
                            alpha = 0.2f
                        )
                    )

                    Text(
                        recomendacion.explicacion,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                } else {
                    Text(
                        "Datos insuficientes para esta recomendación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Text(
                        "Prueba otro criterio o revisa los datos disponibles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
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
