package com.example.gazoapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gazoapp.logic.Tiempo
import com.example.gazoapp.model.*
import java.util.Locale

private enum class FiltroEstado { TODAS, ACTIVAS, INACTIVAS }
private enum class FiltroPrincipal { TODAS, FAVORITAS, VISITADAS }

@Composable
fun PantallaCatalogo(
    viewModel: GazoViewModel,
    onEditar: (Int) -> Unit,
    onDetalle: (Int) -> Unit
) {
    var busqueda by remember { mutableStateOf("") }
    var combustibleSeleccionado by remember { mutableStateOf<TipoCombustible?>(null) }
    var nivelSeleccionado by remember { mutableStateOf<NivelSaturacion?>(null) }
    var filtroEstado by remember { mutableStateOf(FiltroEstado.ACTIVAS) }
    var filtroPrincipal by remember { mutableStateOf(FiltroPrincipal.TODAS) }
    var filtrosExpandido by remember { mutableStateOf(false) }
    var estacionEliminar by remember { mutableStateOf<Gasolinera?>(null) }

    val estaciones by viewModel.gasolineras.collectAsStateWithLifecycle()
    val evaluaciones by viewModel.evaluaciones.collectAsStateWithLifecycle()
    val reportes by viewModel.reportes.collectAsStateWithLifecycle()

    val estacionesFiltradas = estaciones.filter { estacion ->
        val coincideFiltroPrincipal = when (filtroPrincipal) {
            FiltroPrincipal.TODAS -> true
            FiltroPrincipal.FAVORITAS -> estacion.esFavorita
            FiltroPrincipal.VISITADAS -> estacion.visitada
        }
        val coincideBusqueda = estacion.nombre.contains(busqueda, true) ||
                estacion.marca.contains(busqueda, true) ||
                estacion.direccion.contains(busqueda, true) ||
                estacion.municipio.contains(busqueda, true)
        val coincideCombustible = combustibleSeleccionado == null ||
                estacion.precioPorTipo(combustibleSeleccionado!!) != null
        val coincideEstado = when (filtroEstado) {
            FiltroEstado.TODAS -> true
            FiltroEstado.ACTIVAS -> estacion.activa
            FiltroEstado.INACTIVAS -> !estacion.activa
        }
        val ultimoReporte = reportes.filter { it.gasolineraId == estacion.id }
            .maxByOrNull { it.fechaHora }
        val coincideSaturacion = nivelSeleccionado == null ||
                ultimoReporte?.nivel == nivelSeleccionado

        coincideFiltroPrincipal && coincideBusqueda && coincideCombustible &&
                coincideEstado && coincideSaturacion
    }

    val filtrosActivos = listOfNotNull(
        if (filtroEstado != FiltroEstado.ACTIVAS) true else null,
        combustibleSeleccionado?.let { true },
        nivelSeleccionado?.let { true }
    ).size

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Tus estaciones",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Administra tus gasolineras y consulta sus precios",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                label = { Text("Buscar gasolinera") },
                placeholder = { Text("Nombre, marca o municipio") },
                leadingIcon = { Text("⌕", style = MaterialTheme.typography.headlineSmall) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filtroPrincipal == FiltroPrincipal.TODAS,
                    onClick = { filtroPrincipal = FiltroPrincipal.TODAS },
                    label = { Text("Todas") }
                )
                FilterChip(
                    selected = filtroPrincipal == FiltroPrincipal.FAVORITAS,
                    onClick = { filtroPrincipal = FiltroPrincipal.FAVORITAS },
                    label = { Text("★ Favoritas") }
                )
                FilterChip(
                    selected = filtroPrincipal == FiltroPrincipal.VISITADAS,
                    onClick = { filtroPrincipal = FiltroPrincipal.VISITADAS },
                    label = { Text("✓ Visitadas") }
                )
            }

            Box {
                OutlinedButton(
                    onClick = { filtrosExpandido = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = if (filtrosActivos > 0) {
                            "Filtros aplicados ($filtrosActivos)"
                        } else {
                            "Filtrar resultados"
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Text("⌄")
                }

                DropdownMenu(
                    expanded = filtrosExpandido,
                    onDismissRequest = { filtrosExpandido = false },
                    modifier = Modifier.fillMaxWidth(0.92f)
                ) {
                    Column(
                        Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Estado de la estación",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(filtroEstado == FiltroEstado.ACTIVAS, { filtroEstado = FiltroEstado.ACTIVAS }, label = { Text("Activas") })
                            FilterChip(filtroEstado == FiltroEstado.INACTIVAS, { filtroEstado = FiltroEstado.INACTIVAS }, label = { Text("Inactivas") })
                            FilterChip(filtroEstado == FiltroEstado.TODAS, { filtroEstado = FiltroEstado.TODAS }, label = { Text("Todas") })
                        }
                        HorizontalDivider()
                        Text(
                            "Tipo de combustible",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(combustibleSeleccionado == null, { combustibleSeleccionado = null }, label = { Text("Todos") })
                            TipoCombustible.entries.forEach { tipo ->
                                FilterChip(
                                    selected = combustibleSeleccionado == tipo,
                                    onClick = {
                                        combustibleSeleccionado =
                                            if (combustibleSeleccionado == tipo) null else tipo
                                    },
                                    label = { Text(tipo.etiqueta) }
                                )
                            }
                        }
                        HorizontalDivider()
                        Text(
                            "Nivel de saturación",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(nivelSeleccionado == null, { nivelSeleccionado = null }, label = { Text("Todos") })
                            NivelSaturacion.entries.forEach { nivel ->
                                FilterChip(
                                    selected = nivelSeleccionado == nivel,
                                    onClick = {
                                        nivelSeleccionado =
                                            if (nivelSeleccionado == nivel) null else nivel
                                    },
                                    label = { Text(nivel.etiqueta) }
                                )
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = {
                                filtroEstado = FiltroEstado.ACTIVAS
                                combustibleSeleccionado = null
                                nivelSeleccionado = null
                            }) { Text("Restablecer") }
                            TextButton(onClick = { filtrosExpandido = false }) { Text("Listo") }
                        }
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Resultados",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        if (estacionesFiltradas.size == 1) "1 estación encontrada"
                        else "${estacionesFiltradas.size} estaciones encontradas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = CircleShape
                ) {
                    Text(
                        "${estacionesFiltradas.size}",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (estacionesFiltradas.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            "⌕",
                            modifier = Modifier.padding(18.dp),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        "No encontramos gasolineras",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "Prueba con otra búsqueda o cambia los filtros.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 2.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(estacionesFiltradas, key = { it.id }) { estacion ->
                    TarjetaGasolinera(
                        estacion = estacion,
                        evaluaciones = evaluaciones.filter { it.gasolineraId == estacion.id },
                        ultimoReporte = reportes
                            .filter { it.gasolineraId == estacion.id }
                            .maxByOrNull { it.fechaHora },
                        onDetalle = { onDetalle(estacion.id) },
                        onEditar = { onEditar(estacion.id) },
                        onEliminar = { estacionEliminar = estacion },
                        onCambiarFavorita = {
                            viewModel.actualizarFavorita(estacion.id, !estacion.esFavorita)
                        }
                    )
                }
            }
        }
    }

    estacionEliminar?.let { estacion ->
        AlertDialog(
            onDismissRequest = { estacionEliminar = null },
            title = { Text("Eliminar gasolinera") },
            text = {
                Text("¿Estás seguro de eliminar ${estacion.nombre}? Esta acción también eliminará sus registros relacionados.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.eliminarGasolinera(estacion.id)
                        estacionEliminar = null
                    }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { estacionEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun TarjetaGasolinera(
    estacion: Gasolinera,
    evaluaciones: List<Evaluacion>,
    ultimoReporte: ReporteSaturacion?,
    onDetalle: () -> Unit,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onCambiarFavorita: () -> Unit
) {
    val promedio = evaluaciones.map { it.calificacion }.average()

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        estacion.nombre,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (estacion.marca.isNotBlank()) {
                        Text(
                            estacion.marca,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = onCambiarFavorita,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            if (estacion.esFavorita) "★" else "☆",
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (estacion.esFavorita) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    Surface(
                        color = if (estacion.activa) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            if (estacion.activa) "Activa" else "Inactiva",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (estacion.activa) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("⌖", color = MaterialTheme.colorScheme.primary)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        estacion.direccion,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        estacion.municipio,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Desvío de ida",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${String.format(Locale.US, "%.1f", estacion.distanciaDesvioIdaKm)} km",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (estacion.visitada) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        "✓  Estación visitada",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text(
                "Precios de combustible",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            val preciosDisponibles = TipoCombustible.entries.mapNotNull { tipo ->
                estacion.precioPorTipo(tipo)?.let { tipo to it }
            }
            if (preciosDisponibles.isEmpty()) {
                Surface(
                    Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        "Aún no hay precios registrados",
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    preciosDisponibles.take(3).forEach { (tipo, precio) ->
                        Surface(
                            Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    tipo.etiqueta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    formatoPrecio(precio),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "MXN/L",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Evaluaciones",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (evaluaciones.isEmpty()) {
                        Text(
                            "Sin evaluaciones",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            "★ ${String.format(Locale.US, "%.1f", promedio)} / 5 · ${evaluaciones.size}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Saturación",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (ultimoReporte == null) {
                        Text(
                            "Sin reportes",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(ultimoReporte.nivel.etiqueta, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${ultimoReporte.vehiculosEnEspera} vehículos · ${ultimoReporte.esperaMinutos} min",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            Tiempo.descripcionAntiguedad(ultimoReporte.fechaHora),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onEliminar) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = onEditar,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Editar")
                }
                Button(
                    onClick = onDetalle,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Detalles")
                }
            }
        }
    }
}

private fun formatoPrecio(precio: Double): String =
    "\$${String.format(Locale.US, "%.2f", precio)}"
