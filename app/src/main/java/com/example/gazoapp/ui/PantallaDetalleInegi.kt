
package com.example.gazoapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.gazoapp.model.ResultadoInegi

@Composable
fun PantallaDetalleInegi(
    resultado: ResultadoInegi,
    onRegresar: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Detalle del establecimiento",
            style = MaterialTheme.typography.headlineSmall
        )

        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = resultado.nombre,
                    style = MaterialTheme.typography.titleLarge
                )

                HorizontalDivider()

                Text(
                    text = "Municipio",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = resultado.municipio,
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    text = "Dirección",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = resultado.direccion,
                    style = MaterialTheme.typography.bodyLarge
                )

                Text(
                    text = "Identificador INEGI",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = resultado.idInegi,
                    style = MaterialTheme.typography.bodyLarge
                )

                if (resultado.latitud != null && resultado.longitud != null) {
                    Text(
                        text = "Coordenadas",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Text(
                        text = "${resultado.latitud}, ${resultado.longitud}",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        OutlinedButton(
            onClick = onRegresar,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Regresar a los resultados")
        }
    }
}
