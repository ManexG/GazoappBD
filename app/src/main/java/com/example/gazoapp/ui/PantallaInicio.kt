
package com.example.gazoapp.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gazoapp.logic.Estadisticas
import com.example.gazoapp.logic.ResultadoExtremo
import com.example.gazoapp.model.Gasolinera
import com.example.gazoapp.model.TipoCombustible
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CompareArrows


private fun textoExtremo(resultado: ResultadoExtremo?): String {
    if (resultado == null) return "Sin datos"
    val nombres = resultado.estaciones.joinToString(", ") { it.nombre }
    return "$%.2f ($nombres)".format(resultado.valor)
}

private fun textoPromedio(promedio: Double?): String =
    if (promedio == null) "Sin datos" else "$%.2f".format(promedio)

@Composable
fun PantallaInicio(
    viewModel: GazoViewModel,
    onNavegar: (Pantalla) -> Unit
) {
    val gasolineras by viewModel.gasolineras.collectAsStateWithLifecycle()
    val evaluaciones by viewModel.evaluaciones.collectAsStateWithLifecycle()

    val activas = gasolineras.count { it.activa }
    val favoritas = gasolineras.count { it.esFavorita }
    val visitadas = gasolineras.count { it.visitada }

    val mejorEvaluada = Estadisticas.estacionMejorEvaluada(
        gasolineras, evaluaciones
    )

    val promedioMejorEvaluada = mejorEvaluada?.let {
        Estadisticas.promedioEvaluacionesDeEstacion(it.id, evaluaciones)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Encabezado
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                "BIENVENIDO A",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Text(
                "GazoSmart ⛽",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold
            )

            Text(
                "Encuentra dónde cargar mejor y ahorra en cada viaje.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Resumen principal
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        "Estaciones disponibles",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "$activas",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Encuentra tu próxima parada",
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }

                Text("⛽", style = MaterialTheme.typography.displayLarge)
            }
        }

        // Mapa
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Estaciones cerca de ti",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Explora las estaciones registradas en el mapa.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            MapaInicio(
                gasolineras = gasolineras,
                onAbrirMapa = { onNavegar(Pantalla.MAPA) }
            )
        }



// Accesos rápidos
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Accesos rápidos",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AccesoInicio(
                    icono = Icons.Default.LocalGasStation,
                    titulo = "Estaciones",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavegar(Pantalla.CATALOGO) }
                )

                AccesoInicio(
                    icono = Icons.Default.CompareArrows,
                    titulo = "Comparar",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavegar(Pantalla.COMPARADOR) }
                )

                AccesoInicio(
                    icono = Icons.Default.Calculate,
                    titulo = "Calcular",
                    modifier = Modifier.weight(1f),
                    onClick = { onNavegar(Pantalla.CALCULADORA) }
                )
            }

            OutlinedButton(
                onClick = { onNavegar(Pantalla.RECOMENDACIONES) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Ver recomendaciones")
            }
        }



        // Estadísticas
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Tu actividad",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )


            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResumenInicio(
                    icono = Icons.Filled.Star,
                    titulo = "Favoritas",
                    cantidad = favoritas,
                    colorFondo = Color(0xFFE1F3E8),
                    modifier = Modifier.weight(1f)
                )

                ResumenInicio(
                    icono = Icons.Filled.CheckCircle,
                    titulo = "Visitadas",
                    cantidad = visitadas,
                    colorFondo = Color(0xFFECF3EF),
                    modifier = Modifier.weight(1f)
                )

                ResumenInicio(
                    icono = Icons.Filled.LocalGasStation,
                    titulo = "Activas",
                    cantidad = activas,
                    colorFondo = Color(0xFFC8EBD8),
                    modifier = Modifier.weight(1f)
                )
            }

        }


// Precios
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Precios del combustible",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            TipoCombustible.entries.forEach { tipo ->
                val minimo = Estadisticas.precioMinimo(gasolineras, tipo)
                val maximo = Estadisticas.precioMaximo(gasolineras, tipo)
                val promedio = Estadisticas.precioPromedio(gasolineras, tipo)

                val hayPrecios = minimo != null ||
                        maximo != null ||
                        promedio != null

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                tipo.etiqueta,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        if (hayPrecios) {
                            FilaPrecio("Precio mínimo", textoExtremo(minimo))
                            FilaPrecio("Precio máximo", textoExtremo(maximo))
                            FilaPrecio("Promedio", textoPromedio(promedio))
                        } else {
                            Text(
                                "Aún no hay precios registrados",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }



        // Mejor estación evaluada
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Mejor estación evaluada",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                elevation = CardDefaults.cardElevation(3.dp)
            ) {
                if (mejorEvaluada != null && promedioMejorEvaluada != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "🏆",
                                style = MaterialTheme.typography.headlineMedium
                            )
                            Text(
                                "Estación destacada",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Text(
                            mejorEvaluada.nombre,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "★".repeat(
                                    promedioMejorEvaluada
                                        .toInt()
                                        .coerceIn(0, 5)
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.titleLarge
                            )

                            Text(
                                "%.2f / 5".format(promedioMejorEvaluada),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        Text(
                            "Una de las estaciones mejor valoradas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "☆",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            "¡Tu opinión cuenta!",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Text(
                            "Todavía no hay evaluaciones suficientes. " +
                                    "Comparte tu experiencia para ayudar a otros conductores.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }


        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun MapaInicio(
    gasolineras: List<Gasolinera>,
    onAbrirMapa: () -> Unit
) {
    val context = LocalContext.current

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(5.0)
            controller.setCenter(GeoPoint(23.6345, -102.5528))
        }
    }

    LaunchedEffect(gasolineras, mapView) {
        val estaciones = gasolineras.filter {
            it.activa &&
                    it.latitud != null &&
                    it.longitud != null &&
                    it.latitud in -90.0..90.0 &&
                    it.longitud in -180.0..180.0
        }

        mapView.overlays
            .filterIsInstance<Marker>()
            .forEach { mapView.overlays.remove(it) }

        val puntos = mutableListOf<GeoPoint>()

        estaciones.forEach { estacion ->
            val punto = GeoPoint(
                estacion.latitud!!,
                estacion.longitud!!
            )
            puntos.add(punto)

            val marcador = Marker(mapView).apply {
                position = punto
                title = estacion.nombre
                snippet = estacion.direccion
                setAnchor(
                    Marker.ANCHOR_CENTER,
                    Marker.ANCHOR_BOTTOM
                )
            }

            mapView.overlays.add(marcador)
        }

        when {
            puntos.size == 1 -> {
                mapView.controller.setZoom(14.0)
                mapView.controller.setCenter(puntos.first())
            }
            puntos.size > 1 -> {
                mapView.zoomToBoundingBox(
                    BoundingBox.fromGeoPoints(puntos),
                    true,
                    80
                )
            }
            else -> {
                mapView.controller.setZoom(5.0)
                mapView.controller.setCenter(
                    GeoPoint(23.6345, -102.5528)
                )
            }
        }

        mapView.invalidate()
    }

    DisposableEffect(mapView) {
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(245.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(4.dp)
    ) {
        Box {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize(),
                update = { it.onResume() }
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface
            ) {
                Text(
                    "⛽ ${gasolineras.count { it.activa }} activas",
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 8.dp
                    ),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onAbrirMapa,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
            ) {
                Text("Explorar mapa →")
            }
        }
    }
}


@Composable
fun AccesoInicio(
    icono: ImageVector,
    titulo: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(116.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFE1F2E8)
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icono,
                contentDescription = titulo,
                tint = Color(0xFF167447),
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = titulo,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF174D35),
                maxLines = 1
            )
        }
    }
}


@Composable
private fun FilaPrecio(
    titulo: String,
    valor: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            titulo,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            valor,
            fontWeight = FontWeight.SemiBold
        )
    }
}


@Composable
private fun ResumenInicio(
    icono: ImageVector,
    titulo: String,
    cantidad: Int,
    colorFondo: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(132.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = colorFondo
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icono,
                contentDescription = titulo,
                tint = Color(0xFF168653),
                modifier = Modifier.size(27.dp)
            )

            Text(
                "$cantidad",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF183D2C)
            )

            Text(
                titulo,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF426454)
            )
        }
    }
}

