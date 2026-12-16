
package com.example.gazoapp.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gazoapp.model.TipoCombustible
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Comparador de precios (RF-06). */
@Composable
fun PantallaComparador(viewModel: GazoViewModel) {
    var tipoSeleccionado by remember {
        mutableStateOf(TipoCombustible.REGULAR)
    }

    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val cargas by viewModel.cargas.collectAsStateWithLifecycle()

    val ahora = LocalDateTime.now()

    val ultimasCargas = cargas
        .filter { it.tipoCombustible == tipoSeleccionado }
        .groupBy { it.gasolineraId }
        .mapValues { (_, registros) ->
            registros.maxByOrNull { it.fecha }!!
        }

    val elegibles = gasolineras.mapNotNull { estacion ->
        if (!estacion.activa) return@mapNotNull null

        val precioCatalogo = estacion.precioPorTipo(tipoSeleccionado)
        val ultimaCarga = ultimasCargas[estacion.id]

        val precio = precioCatalogo ?: ultimaCarga?.precioPorLitro
        ?: return@mapNotNull null

        Triple(
            estacion,
            precio,
            if (precioCatalogo == null) ultimaCarga else null
        )
    }.sortedBy { it.second }

    val minimo = elegibles.minOfOrNull { it.second }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "AHORRA EN CADA CARGA",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )



            Text(
                "Compara precios y descubre cuánto puedes ahorrar.",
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    "Tipo de combustible",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            leadingIcon = if (tipo == tipoSeleccionado) {
                                {
                                    Text("✓")
                                }
                            } else {
                                null
                            }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Estaciones disponibles",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    "${elegibles.size}",
                    modifier = Modifier.padding(
                        horizontal = 14.dp,
                        vertical = 6.dp
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        if (elegibles.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(
                        alpha = 0.55f
                    )
                ),
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "⛽",
                                style = MaterialTheme.typography.headlineMedium
                            )
                        }
                    }

                    Text(
                        "Sin precios disponibles",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        "Todavía no hay precios registrados para ${tipoSeleccionado.etiqueta}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            val mejor = elegibles.first()

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = MaterialTheme.shapes.extraLarge,
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "★  MEJOR PRECIO DE REFERENCIA",
                        color = MaterialTheme.colorScheme.onPrimary.copy(
                            alpha = 0.85f
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )

                    Text(
                        "$%.2f/L".format(mejor.second),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )

                    Text(
                        mejor.first.nombre,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(
                    elegibles,
                    key = { it.first.id }
                ) { resultado ->

                    val estacion = resultado.first
                    val precio = resultado.second
                    val cargaReferencia = resultado.third

                    val esMejor = precio == minimo

                    val dias = cargaReferencia?.let {
                        Duration.between(it.fecha, ahora)
                            .toDays()
                            .coerceAtLeast(0)
                    }

                    val antiguedad = when {
                        cargaReferencia == null -> "Precio de catálogo"
                        dias == 0L -> "Registrado hoy"
                        dias == 1L -> "Hace 1 día"
                        else -> "Hace $dias días"
                    }

                    val advertencia = dias != null && dias > 7
                    val diferencia = precio - mejor.second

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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        estacion.nombre,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                    )

                                    Text(
                                        estacion.municipio,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Text(
                                    "$%.2f/L".format(precio),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant
                            )

                            Text(
                                antiguedad,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (advertencia) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )

                            if (cargaReferencia != null) {
                                Text(
                                    "Tu última carga: " +
                                            cargaReferencia.fecha.format(
                                                DateTimeFormatter.ofPattern(
                                                    "dd/MM/yyyy HH:mm"
                                                )
                                            ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (advertencia) {
                                Text(
                                    "Este dato tiene más de 7 días. Comprueba el precio antes de acudir.",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            if (esMejor) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = MaterialTheme.shapes.large
                                ) {
                                    Text(
                                        "★ Mejor precio",
                                        modifier = Modifier.padding(
                                            horizontal = 12.dp,
                                            vertical = 7.dp
                                        ),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                                    )
                                }
                            } else {
                                Text(
                                    "Está $%.2f/L por encima del mejor precio"
                                        .format(diferencia),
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
}


