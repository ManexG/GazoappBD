
package com.example.gazoapp.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gazoapp.model.ResultadoInegi

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuscarInegi(
    viewModel: GazoViewModel,
    onVerDetalle: (ResultadoInegi) -> Unit
) {
    val entidades = listOf(
        "Aguascalientes" to "01",
        "Baja California" to "02",
        "Baja California Sur" to "03",
        "Campeche" to "04",
        "Coahuila" to "05",
        "Colima" to "06",
        "Chiapas" to "07",
        "Chihuahua" to "08",
        "Ciudad de México" to "09",
        "Durango" to "10",
        "Guanajuato" to "11",
        "Guerrero" to "12",
        "Hidalgo" to "13",
        "Jalisco" to "14",
        "Estado de México" to "15",
        "Michoacán" to "16",
        "Morelos" to "17",
        "Nayarit" to "18",
        "Nuevo León" to "19",
        "Oaxaca" to "20",
        "Puebla" to "21",
        "Querétaro" to "22",
        "Quintana Roo" to "23",
        "San Luis Potosí" to "24",
        "Sinaloa" to "25",
        "Sonora" to "26",
        "Tabasco" to "27",
        "Tamaulipas" to "28",
        "Tlaxcala" to "29",
        "Veracruz" to "30",
        "Yucatán" to "31",
        "Zacatecas" to "32"
    )

    var entidadSeleccionada by remember {
        mutableStateOf(entidades.first { it.second == "16" })
    }

    var menuAbierto by remember {
        mutableStateOf(false)
    }

    val estadoBusqueda by viewModel.busquedaInegi.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Buscar gasolineras en INEGI",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "Selecciona una entidad federativa para consultar establecimientos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = "Entidad federativa",
            style = MaterialTheme.typography.titleMedium
        )

        ExposedDropdownMenuBox(
            expanded = menuAbierto,
            onExpandedChange = {
                menuAbierto = !menuAbierto
            }
        ) {
            OutlinedTextField(
                value = entidadSeleccionada.first,
                onValueChange = {},
                readOnly = true,
                label = { Text("Selecciona una entidad") },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(
                        expanded = menuAbierto
                    )
                },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )

            ExposedDropdownMenu(
                expanded = menuAbierto,
                onDismissRequest = {
                    menuAbierto = false
                }
            ) {
                entidades.forEach { entidad ->
                    DropdownMenuItem(
                        text = { Text(entidad.first) },
                        onClick = {
                            entidadSeleccionada = entidad
                            menuAbierto = false
                        }
                    )
                }
            }
        }

        Button(
            onClick = {
                viewModel.buscarEnInegi(entidadSeleccionada.second)
            },
            enabled = estadoBusqueda !is EstadoBusquedaInegi.Cargando,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("⌕  Buscar establecimientos")
        }

        when (val estado = estadoBusqueda) {
            EstadoBusquedaInegi.Inicial -> {
                Text(
                    text = "Selecciona una entidad y presiona Buscar para consultar INEGI.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            EstadoBusquedaInegi.Cargando -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Text(
                    text = "Consultando establecimientos en INEGI...",
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            is EstadoBusquedaInegi.Error -> {
                Text(
                    text = estado.mensaje,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            is EstadoBusquedaInegi.Exito -> {
                Text(
                    text = "Resultados encontrados: ${estado.resultados.size}",
                    style = MaterialTheme.typography.titleMedium
                )

                if (estado.resultados.isEmpty()) {
                    Text(
                        text = "INEGI no encontró establecimientos para esta entidad.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = estado.resultados,
                            key = { it.idInegi }
                        ) { resultado ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onVerDetalle(resultado)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = resultado.nombre,
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    Text(text = resultado.municipio)

                                    Text(
                                        text = resultado.direccion,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Text(
                                        text = "Ver detalle",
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
}
