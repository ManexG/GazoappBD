package com.example.gazoapp.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import com.example.gazoapp.model.Ubicacion
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import java.io.IOException

private const val INTERVALO_MS = 2_000L
private const val ESPERA_PRIMERA_LECTURA_MS = 60_000L

/** Lecturas del GPS con `LocationManager`; deja de escuchar al cancelar la colección. */
class ProveedorUbicacion(private val contexto: Context) {

    /** Falla con un mensaje para el usuario: sin permiso, GPS apagado o sin señal. */
    @SuppressLint("MissingPermission")
    fun ubicaciones(): Flow<Ubicacion> = callbackFlow {
        if (contexto.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            throw SecurityException("Falta el permiso de ubicación precisa.")
        }
        val gestor = contexto.getSystemService(LocationManager::class.java)
        if (!gestor.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            throw IOException("El GPS está apagado.")
        }

        val sinSenal = launch {
            delay(ESPERA_PRIMERA_LECTURA_MS)
            close(IOException("Sin señal de GPS. Intenta en un lugar despejado."))
        }
        val oyente = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                sinSenal.cancel()
                trySend(
                    Ubicacion(
                        location.latitude,
                        location.longitude,
                        if (location.hasAccuracy()) location.accuracy else null
                    )
                )
            }

            override fun onProviderDisabled(provider: String) {
                close(IOException("El GPS está apagado."))
            }

            // Antes de API 30 estos métodos no tienen implementación por defecto.
            override fun onProviderEnabled(provider: String) = Unit

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }

        gestor.requestLocationUpdates(
            LocationManager.GPS_PROVIDER, INTERVALO_MS, 0f, oyente, Looper.getMainLooper()
        )
        awaitClose { gestor.removeUpdates(oyente) }
    }
}
