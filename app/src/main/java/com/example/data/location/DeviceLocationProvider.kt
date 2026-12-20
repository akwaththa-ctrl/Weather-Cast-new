package com.example.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.model.SavedLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

class DeviceLocationProvider(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentLocation(): SavedLocation? {
        if (!hasLocationPermission()) return null

        val fusedLocation = withTimeoutOrNull(7000L) {
            fetchViaFusedClient()
        } ?: fetchViaLocationManager() ?: return null

        return reverseGeocode(fusedLocation.latitude, fusedLocation.longitude)
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchViaFusedClient(): Location? = suspendCancellableCoroutine { cont ->
        try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        if (cont.isActive) cont.resume(loc)
                    } else {
                        client.lastLocation.addOnSuccessListener { last ->
                            if (cont.isActive) cont.resume(last)
                        }.addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        } catch (_: Exception) {
            if (cont.isActive) cont.resume(null)
        }
    }

    @SuppressLint("MissingPermission")
    private fun fetchViaLocationManager(): Location? {
        return try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            val providers = listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER
            )
            providers.mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }.maxByOrNull { it.time }
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(lat: Double, lon: Double): SavedLocation = withContext(Dispatchers.IO) {
        var city = String.format(Locale.US, "%.2f°N, %.2f°E", lat, lon)
        var region = ""
        var country = "Sri Lanka"
        try {
            if (Geocoder.isPresent()) {
                val geocoder = Geocoder(context, Locale.ENGLISH)
                val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lon, 1) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    }
                } else {
                    geocoder.getFromLocation(lat, lon, 1)
                }
                val first = addresses?.firstOrNull()
                if (first != null) {
                    city = first.locality ?: first.subAdminArea ?: first.adminArea ?: city
                    region = first.adminArea ?: ""
                    country = first.countryName ?: ""
                }
            }
        } catch (_: Exception) {
            // Fallback to coordinate label if Geocoder service is unavailable
        }
        SavedLocation(
            id = "gps_current",
            name = city,
            region = region,
            country = country,
            latitude = lat,
            longitude = lon,
            isFavorite = false,
            isCurrentGps = true
        )
    }
}
