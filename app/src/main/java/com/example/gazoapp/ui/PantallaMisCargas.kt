package com.example.gazoapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gazoapp.logic.HistorialPrecios
import com.example.gazoapp.logic.Tiempo
import com.example.gazoapp.logic.Validaciones
import com.example.gazoapp.model.TipoCombustible
import com.example.gazoapp.ui.components.CampoNumerico
import com.example.gazoapp.ui.components.EstadoVacio
import java.time.format.DateTimeFormatter
import java.util.Locale


private val formateadorFechaMisCargas =
    DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

@Composable
fun PantallaMisCargas(
    viewModel: GazoViewModel,
    gasolineraPreseleccionadaId: Int? = null,
    horaPreseleccionadaMs: Long? = null
) {
    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val cargasActuales by viewModel.cargas.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var estacionSeleccionadaId by remember(gasolineraPreseleccionadaId) {
        mutableStateOf(gasolineraPreseleccionadaId ?: gasolineras.firstOrNull()?.id)
    }
    var estacionMenuExpandido by remember { mutableStateOf(false) }
    var combustibleSeleccionado by remember { mutableStateOf(TipoCombustible.REGULAR) }
    var litrosTexto by remember { mutableStateOf("") }
    var precioTexto by remember { mutableStateOf("") }
    var errores by remember { mutableStateOf<List<String>>(emptyList()) }
    var mensajeExito by remember { mutableStateOf<String?>(null) }

    val estacionSeleccionada = gasolineras.find { it.id == estacionSeleccionadaId }
    val cargas = cargasActuales.sortedByDescending { it.fecha }
    val costoAcumulado = HistorialPrecios.costoTotalCargas(cargas)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    "Control de combustible",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    "Registra tus abastecimientos y lleva el control de tu gasto.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            "Gasto acumulado",
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            String.format(Locale.US, "$%.2f", costoAcumulado),
                            color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${cargas.size} carga(s) registradas",
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Text(
                        "⛽",
                        style = MaterialTheme.typography.displaySmall
                    )
                }
            }
        }

        if (gasolineras.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Primero agrega una estación",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        EstadoVacio(
                            "Registra primero una gasolinera en el catálogo para poder anotar cargas."
                        )
                    }
                }
            }
        } else {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "Nueva carga",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Completa los datos del abastecimiento.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box {
                            OutlinedButton(
                                onClick = { estacionMenuExpandido = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Text(
                                    text = estacionSeleccionada?.nombre ?: "Selecciona una estación",
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                Text("⌄")
                            }
                            DropdownMenu(
                                expanded = estacionMenuExpandido,
                                onDismissRequest = { estacionMenuExpandido = false },
                                modifier = Modifier.fillMaxWidth(0.92f)
                            ) {
                                gasolineras.forEach { estacion ->
                                    DropdownMenuItem(
                                        text = { Text(estacion.nombre) },
                                        onClick = {
                                            estacionSeleccionadaId = estacion.id
                                            estacionMenuExpandido = false
                                        }
                                    )
                                }
                            }
                        }

                        Text(
                            "Tipo de combustible",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TipoCombustible.entries.forEach { tipo ->
                                FilterChip(
                                    selected = tipo == combustibleSeleccionado,
                                    onClick = { combustibleSeleccionado = tipo },
                                    label = { Text(tipo.etiqueta) }
                                )
                            }
                        }

                        CampoNumerico(litrosTexto, { litrosTexto = it }, "Litros")
                        CampoNumerico(
                            precioTexto,
                            { precioTexto = it },
                            "Precio por litro (MXN)"
                        )

                        if (errores.isNotEmpty()) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    errores.forEach { mensaje ->
                                        Text(
                                            mensaje,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }

                        mensajeExito?.let { mensaje ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    mensaje,
                                    modifier = Modifier.padding(12.dp),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }

                        Button(
                            onClick = {
                                mensajeExito = null
                                val estacion = estacionSeleccionada
                                val litros = litrosTexto.toDoubleOrNull()
                                val precio = precioTexto.toDoubleOrNull()
                                val mensajes = mutableListOf<String>()

                                if (estacion == null) {
                                    mensajes += "Selecciona una estación"
                                }

                                if (litros == null || precio == null) {
                                    mensajes += "Completa litros y precio con un número"
                                } else {
                                    mensajes += Validaciones.validarCargaCombustible(litros, precio)
                                }

                                if (
                                    mensajes.isEmpty() &&
                                    estacion != null &&
                                    litros != null &&
                                    precio != null
                                ) {
                                    viewModel.limpiarError()
                                    val operacion = viewModel.agregarCargaCombustible(
                                        gasolineraId = estacion.id,
                                        tipoCombustible = combustibleSeleccionado,
                                        litros = litros,
                                        precioPorLitro = precio,
                                        fecha = horaPreseleccionadaMs?.let {
                                            java.time.LocalDateTime.ofInstant(
                                                java.time.Instant.ofEpochMilli(it), java.time.ZoneId.systemDefault()
                                            )
                                        } ?: java.time.LocalDateTime.now()
                                    )

                                    scope.launch {
                                        operacion.join()
                                        val error = viewModel.error.value
                                        if (error == null) {
                                            litrosTexto = ""
                                            precioTexto = ""
                                            errores = emptyList()
                                            mensajeExito = "Carga registrada correctamente."
                                        } else {
                                            errores = listOf(error)
                                        }
                                    }
                                } else {
                                    errores = mensajes
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(15.dp)
                        ) {
                            Text(
                                "Registrar carga",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Historial de cargas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        "${cargas.size}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (cargas.isEmpty()) {
            item {
                EstadoVacio("Aún no registras ninguna carga.")
            }
        } else {
            items(cargas, key = { it.id }) { carga ->
                val estacion = gasolineras.firstOrNull { it.id == carga.gasolineraId }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    estacion?.nombre ?: "Estación eliminada",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    carga.fecha.format(formateadorFechaMisCargas),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                String.format(Locale.US, "$%.2f", carga.costoTotal),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EtiquetaCarga(
                                texto = carga.tipoCombustible.etiqueta,
                                modifier = Modifier.weight(1f)
                            )
                            EtiquetaCarga(
                                texto = "${carga.litros} L",
                                modifier = Modifier.weight(1f)
                            )
                            EtiquetaCarga(
                                texto = String.format(Locale.US, "$%.2f/L", carga.precioPorLitro),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            Tiempo.descripcionAntiguedad(carga.fecha),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EtiquetaCarga(
    texto: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            texto,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
