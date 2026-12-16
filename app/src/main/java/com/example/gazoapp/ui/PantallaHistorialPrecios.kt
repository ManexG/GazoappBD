package com.example.gazoapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gazoapp.logic.HistorialPrecios
import com.example.gazoapp.logic.TendenciaPrecio
import com.example.gazoapp.logic.Tiempo
import com.example.gazoapp.model.RegistroPrecio
import com.example.gazoapp.model.TipoCombustible
import com.example.gazoapp.ui.components.EstadoVacio
import java.time.format.DateTimeFormatter

private val formateadorFechaHistorial = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

private data class FilaHistorial(
    val registro: RegistroPrecio,
    val tendencia: TendenciaPrecio?
)

private fun colorTendencia(tendencia: TendenciaPrecio?): Color = when (tendencia) {
    TendenciaPrecio.SUBE -> Color(0xFFC62828)
    TendenciaPrecio.BAJA -> Color(0xFF2E7D32)
    TendenciaPrecio.SIN_CAMBIO -> Color(0xFF757575)
    null -> Color(0xFF757575)
}

private fun textoTendencia(tendencia: TendenciaPrecio?): String = when (tendencia) {
    TendenciaPrecio.SUBE -> "▲ Subió"
    TendenciaPrecio.BAJA -> "▼ Bajó"
    TendenciaPrecio.SIN_CAMBIO -> "— Sin cambio"
    null -> "Primer registro"
}


@Composable
fun PantallaHistorialPrecios(
    viewModel: GazoViewModel,
    gasolineraPreseleccionadaId: Int? = null
) {
    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val todosRegistros by viewModel.registrosPrecio.collectAsStateWithLifecycle()

    var estacionSeleccionadaId by remember(gasolineraPreseleccionadaId) {
        mutableStateOf(
            gasolineraPreseleccionadaId ?: gasolineras.firstOrNull()?.id
        )
    }

    var estacionMenuExpandido by remember { mutableStateOf(false) }
    var combustibleSeleccionado by remember {
        mutableStateOf(TipoCombustible.REGULAR)
    }

    val estacionSeleccionada = gasolineras.find {
        it.id == estacionSeleccionadaId
    }

    val registros = if (estacionSeleccionada != null) {
        todosRegistros.filter {
            it.gasolineraId == estacionSeleccionada.id &&
                    it.tipoCombustible == combustibleSeleccionado
        }
    } else {
        emptyList()
    }

    val ordenadosAsc = HistorialPrecios.historialOrdenado(registros)

    val filas = ordenadosAsc.mapIndexed { indice, registro ->
        val anterior = ordenadosAsc.getOrNull(indice - 1)

        FilaHistorial(
            registro = registro,
            tendencia = anterior?.let {
                HistorialPrecios.tendenciaEntre(registro.precio, it.precio)
            }
        )
    }.reversed()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.20f)
            )
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(vertical = 20.dp)
    ) {
        item {
            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    "ANÁLISIS DE PRECIOS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                )


                Text(
                    "Consulta cómo ha cambiado el precio de cada combustible en tus estaciones.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (gasolineras.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Sin estaciones disponibles",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                        Text(
                            "Registra primero una gasolinera en el catálogo para consultar su historial.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Estación de servicio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )

                        Text(
                            "Selecciona la estación que deseas consultar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Box {
                            OutlinedButton(
                                onClick = {
                                    estacionMenuExpandido = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large
                            ) {
                                Text(
                                    text = estacionSeleccionada?.nombre
                                        ?: "Selecciona una estación",
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Text(
                                    if (estacionMenuExpandido) "▲" else "▼",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            DropdownMenu(
                                expanded = estacionMenuExpandido,
                                onDismissRequest = {
                                    estacionMenuExpandido = false
                                },
                                modifier = Modifier.fillMaxWidth(0.92f)
                            ) {
                                gasolineras.forEach { estacion ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(estacion.nombre)
                                        },
                                        onClick = {
                                            estacionSeleccionadaId = estacion.id
                                            estacionMenuExpandido = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(2.dp)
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TipoCombustible.entries.forEach { tipo ->
                                FilterChip(
                                    selected = tipo == combustibleSeleccionado,
                                    onClick = {
                                        combustibleSeleccionado = tipo
                                    },
                                    label = {
                                        Text(tipo.etiqueta)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (filas.size < 2) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Aún no hay suficiente historial",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )

                            Text(
                                "Se necesitan más registros de ${combustibleSeleccionado.etiqueta} para mostrar la tendencia de ${estacionSeleccionada?.nombre ?: "esta estación"}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            } else {
                item {
                    Text(
                        "Registros de precios",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                items(filas, key = { it.registro.id }) { fila ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        "Precio registrado",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Text(
                                        "$%.2f".format(fila.registro.precio),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = colorTendencia(fila.tendencia)
                                        .copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        textoTendencia(fila.tendencia),
                                        modifier = Modifier.padding(
                                            horizontal = 10.dp,
                                            vertical = 7.dp
                                        ),
                                        color = colorTendencia(fila.tendencia),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                    )
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            Text(
                                fila.registro.fecha.format(formateadorFechaHistorial),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                Tiempo.descripcionAntiguedad(fila.registro.fecha),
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



