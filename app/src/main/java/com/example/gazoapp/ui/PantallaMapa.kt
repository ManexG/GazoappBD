
package com.example.gazoapp.ui

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.gazoapp.logic.DeteccionCarga
import com.example.gazoapp.logic.EstadoSeguimiento
import com.example.gazoapp.model.Gasolinera
import com.example.gazoapp.model.Ubicacion
import kotlinx.coroutines.launch
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.text.DateFormat
import java.util.Date

private const val PRECISION_MAXIMA_METROS = 50f

@Composable
fun PantallaMapa(
    viewModel: GazoViewModel,
    modifier: Modifier = Modifier,
    /** Recibe el id de la estación donde el usuario confirmó que cargó gasolina. */
    onCargaConfirmada: (estacionId: Int, entradaMs: Long) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current

    val gasolineras by viewModel.gasolineras.collectAsState()
    val errorUbicacion by viewModel.errorUbicacion.collectAsState()
    val estadoSeguimiento by viewModel.seguimiento.estado.collectAsState()
    val errorCercanas by viewModel.errorCercanas.collectAsState()

    var tienePermiso by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var ultimaUbicacion by remember { mutableStateOf<Ubicacion?>(null) }
    var horaLectura by remember { mutableStateOf<String?>(null) }
    var precisionLectura by remember { mutableStateOf<Float?>(null) }
    var estacionSeleccionada by remember { mutableStateOf<Gasolinera?>(null) }
    // La primera vez que hay estaciones con ubicación, la cámara las encuadra.
    var enfocado by remember { mutableStateOf(false) }

    val detector = remember { DeteccionCarga() }
    val gasolinerasActuales by rememberUpdatedState(gasolineras)
    var cargaProbable by remember { mutableStateOf<DeteccionCarga.CargaProbable?>(null) }

    val solicitarPermiso = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permisos ->
        tienePermiso =
            permisos[Manifest.permission.ACCESS_FINE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!tienePermiso) {
            solicitarPermiso.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val conUbicacion = gasolineras.count { it.activa && it.latitud != null && it.longitud != null }
    val sinUbicacion = gasolineras.count { it.activa && (it.latitud == null || it.longitud == null) }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(6.0)
            controller.setCenter(GeoPoint(23.6345, -102.5528))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    val marcadorGps = remember(mapView) {
        Marker(mapView).apply {
            title = "Mi ubicación"
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        }.also {
            mapView.overlays.add(it)
        }
    }

    val marcadoresGasolineras = remember(mapView) {
        mutableMapOf<Int, Marker>()
    }

    val polilineas = remember(mapView) {
        mutableListOf<Polyline>()
    }

    // Crear y actualizar los marcadores de las gasolineras guardadas.
    LaunchedEffect(gasolineras, mapView) {
        val estacionesValidas = gasolineras.filter {
            it.activa &&
                    it.latitud != null &&
                    it.longitud != null &&
                    it.latitud in -90.0..90.0 &&
                    it.longitud in -180.0..180.0
        }

        val idsValidos = estacionesValidas.map { it.id }.toSet()

        val idsEliminar = marcadoresGasolineras.keys
            .filter { it !in idsValidos }

        idsEliminar.forEach { id ->
            val marcador = marcadoresGasolineras.remove(id)
            if (marcador != null) {
                mapView.overlays.remove(marcador)
            }
        }

        estacionesValidas.forEach { estacion ->
            val punto = GeoPoint(
                estacion.latitud!!,
                estacion.longitud!!
            )

            val marcador = marcadoresGasolineras[estacion.id]

            if (marcador == null) {
                val nuevoMarcador = Marker(mapView).apply {
                    position = punto
                    title = estacion.nombre
                    snippet = estacion.direccion
                    setAnchor(
                        Marker.ANCHOR_CENTER,
                        Marker.ANCHOR_BOTTOM
                    )

                    setOnMarkerClickListener { _, _ ->
                        estacionSeleccionada = estacion
                        mapView.controller.animateTo(punto)
                        true
                    }
                }

                marcadoresGasolineras[estacion.id] = nuevoMarcador
                mapView.overlays.add(nuevoMarcador)
            } else {
                marcador.position = punto
                marcador.title = estacion.nombre
                marcador.snippet = estacion.direccion

                marcador.setOnMarkerClickListener { _, _ ->
                    estacionSeleccionada = estacion
                    mapView.controller.animateTo(punto)
                    true
                }
            }
        }

        if (!enfocado && marcadoresGasolineras.isNotEmpty()) {
            enfocado = true
            if (mapView.isLayoutOccurred) mapView.enfocar(marcadoresGasolineras.values.map { it.position })
            else mapView.addOnFirstLayoutListener { _, _, _, _, _ ->
                mapView.enfocar(marcadoresGasolineras.values.map { it.position })
            }
        }

        mapView.invalidate()
    }

    // Recibir las lecturas GPS.
    LaunchedEffect(tienePermiso) {
        if (tienePermiso) {
            var centrarPrimeraLectura = true

            viewModel.ubicaciones().collect { lectura ->
                if (
                    lectura.precisionMetros != null &&
                    lectura.precisionMetros > PRECISION_MAXIMA_METROS
                ) {
                    return@collect
                }

                ultimaUbicacion = lectura
                precisionLectura = lectura.precisionMetros
                horaLectura = DateFormat.getTimeInstance().format(Date())

                val punto = GeoPoint(
                    lectura.latitud,
                    lectura.longitud
                )

                marcadorGps.position = punto

                if (centrarPrimeraLectura) {
                    viewModel.buscarCercanas(lectura)
                    if (!enfocado) {
                        mapView.controller.animateTo(punto)
                        mapView.controller.setZoom(17.0)
                    }
                }
                centrarPrimeraLectura = false

                val coordenadas = gasolinerasActuales
                    .filter { it.activa && it.latitud != null && it.longitud != null }
                    .associate { it.id to Ubicacion(it.latitud!!, it.longitud!!) }
                detector.procesar(lectura, System.currentTimeMillis(), coordenadas)
                    ?.let { cargaProbable = it }

                mapView.invalidate()
            }
        }
    }

    // Dibujar la ruta activa.
    // Fase 16: la detección solo funciona con la app en pantalla, así que no se apaga durante el seguimiento.
    SideEffect { mapView.keepScreenOn = estadoSeguimiento !is EstadoSeguimiento.Inactivo }

    LaunchedEffect(estadoSeguimiento) {
        polilineas.forEach { mapView.overlays.remove(it) }
        polilineas.clear()

        val estadoActual = estadoSeguimiento

        if (estadoActual is EstadoSeguimiento.EnRuta) {
            val ruta = estadoActual.ruta

            if (ruta.puntos.isNotEmpty()) {
                val linea = Polyline(mapView).apply {
                    setPoints(
                        ruta.puntos.map {
                            GeoPoint(it.latitud, it.longitud)
                        }
                    )
                }

                polilineas.add(linea)
                mapView.overlays.add(linea)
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

    cargaProbable?.let { carga ->
        val nombre = gasolineras.find { it.id == carga.estacionId }?.nombre ?: "la estación"
        AlertDialog(
            onDismissRequest = { cargaProbable = null },
            title = { Text("¿Cargaste gasolina?") },
            text = { Text("Estuviste un rato en $nombre. Si cargaste, registra los litros y el precio.") },
            confirmButton = {
                TextButton(onClick = {
                    cargaProbable = null
                    onCargaConfirmada(carga.estacionId, carga.entradaMs)
                }) { Text("Sí, registrar") }
            },
            dismissButton = { TextButton(onClick = { cargaProbable = null }) { Text("No") } }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
    ) {
        // Encabezado compacto
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Explora estaciones",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Gasolineras cercanas y navegación en tiempo real",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "⛽ $conUbicacion estaciones" +
                            if (sinUbicacion > 0) " · $sinUbicacion sin ubicación" else "",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                val estadoGps = when {
                    !tienePermiso -> "Permiso requerido"
                    errorUbicacion != null -> "GPS con error"
                    ultimaUbicacion == null -> "Buscando GPS"
                    else -> "GPS activo"
                }
                val colorEstado = if (tienePermiso && errorUbicacion == null && ultimaUbicacion != null) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                }
                Surface(color = colorEstado, shape = RoundedCornerShape(50)) {
                    Text(
                        text = estadoGps,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            when {
                !tienePermiso -> Text(
                    "Se necesita permiso de ubicación precisa para mostrar tu posición.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1
                )
                errorUbicacion != null -> Text(
                    "GPS: $errorUbicacion",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 1
                )
                else -> Text(
                    if (ultimaUbicacion != null)
                        "Última lectura: ${horaLectura ?: "—"} · Precisión: ${
                            precisionLectura?.let { "%.1f m".format(it) } ?: "No disponible"
                        }"
                    else "Esperando lectura…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        // El mapa ocupa el espacio disponible; los paneles aparecen encima sin
        // quitarle espacio ni alterar los marcadores o las rutas.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clipToBounds()
        ) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize(),
                update = { it.onResume() }
            )

            Column(
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.TopEnd)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    enabled = ultimaUbicacion != null,
                    onClick = {
                        ultimaUbicacion?.let {
                            mapView.controller.animateTo(GeoPoint(it.latitud, it.longitud))
                            mapView.controller.setZoom(16.0)
                        }
                    }
                ) { Text("📍 Mi ubicación") }
                FilledTonalButton(
                    enabled = marcadoresGasolineras.isNotEmpty(),
                    onClick = { mapView.enfocar(marcadoresGasolineras.values.map { it.position }) }
                ) { Text("⛽ Ver estaciones") }
                FilledTonalButton(
                    enabled = ultimaUbicacion != null,
                    onClick = { ultimaUbicacion?.let { viewModel.buscarCercanas(it) } }
                ) { Text("🔎 Buscar cercanas") }
                errorCercanas?.let {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            it,
                            modifier = Modifier.padding(8.dp).widthIn(max = 220.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(androidx.compose.ui.Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (estadoSeguimiento !is EstadoSeguimiento.Inactivo) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (val estado = estadoSeguimiento) {
                                EstadoSeguimiento.Inactivo -> Unit
                                EstadoSeguimiento.Buscando -> {
                                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text("Calculando la mejor ruta…")
                                    }
                                }
                                is EstadoSeguimiento.EnRuta -> {
                                    Text(
                                        "Navegación activa",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        "%.1f km · %.0f min".format(
                                            estado.ruta.distanciaKm,
                                            estado.ruta.duracionMinutos
                                        ),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (estado.alternativas.isNotEmpty()) {
                                        Text(
                                            "Rutas alternativas",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        estado.alternativas.forEachIndexed { indice, ruta ->
                                            TextButton(
                                                onClick = { viewModel.seguimiento.elegirRuta(ruta) }
                                            ) {
                                                Text(
                                                    "Ruta ${indice + 1} · %.1f km".format(ruta.distanciaKm)
                                                )
                                            }
                                        }
                                    }
                                    estado.aviso?.let {
                                        Text(
                                            it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { viewModel.seguimiento.otraRuta() },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Otra ruta") }
                                        Button(
                                            onClick = { viewModel.seguimiento.detener() },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Detener") }
                                    }
                                }
                                is EstadoSeguimiento.Llegada -> {
                                    Text(
                                        "¡Has llegado a la gasolinera!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    TextButton(onClick = { viewModel.seguimiento.detener() }) {
                                        Text("Finalizar")
                                    }
                                }
                                is EstadoSeguimiento.Error -> {
                                    Text(
                                        "No se pudo iniciar el seguimiento",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        estado.mensaje,
                                        color = MaterialTheme.colorScheme.error,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    TextButton(onClick = { viewModel.seguimiento.detener() }) {
                                        Text("Cerrar")
                                    }
                                }
                            }
                        }
                    }
                }

                estacionSeleccionada?.let { estacion ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        estacion.nombre,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        "${estacion.direccion}, ${estacion.municipio}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(onClick = { estacionSeleccionada = null }) {
                                    Text("Cerrar")
                                }
                            }
                            Button(
                                onClick = { viewModel.seguimiento.iniciar(estacion) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = tienePermiso && ultimaUbicacion != null
                            ) {
                                Text("Iniciar seguimiento")
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Encuadra todos los puntos; con uno solo, lo centra con un zoom de calle. */
private fun MapView.enfocar(puntos: List<GeoPoint>) {
    if (puntos.size == 1) {
        controller.setZoom(15.0)
        controller.setCenter(puntos.first())
    } else if (puntos.isNotEmpty()) {
        zoomToBoundingBox(BoundingBox.fromGeoPoints(puntos), true, 120)
    }
}
