package com.example.badmintonbookingapp.util

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class UserLocationState(
    val latitude: Double = BadmiLocationHelper.DEFAULT_LAT,
    val longitude: Double = BadmiLocationHelper.DEFAULT_LNG,
    val isRealGps: Boolean = false,
    val statusLabel: String = "Trung tâm TP.HCM (mặc định)",
)

object BadmiLocationHelper {
    const val DEFAULT_LAT = 10.7769
    const val DEFAULT_LNG = 106.7009

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    /**
     * Fetches the device's current GPS coordinates via FusedLocationProviderClient.
     * Falls back safely to default TP.HCM coordinates (10.7769, 106.7009) if permission
     * is denied, GPS is disabled, or location cannot be retrieved.
     */
    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation(
        context: Context,
        onResult: (UserLocationState) -> Unit,
    ) {
        if (!hasLocationPermission(context)) {
            onResult(
                UserLocationState(
                    latitude = DEFAULT_LAT,
                    longitude = DEFAULT_LNG,
                    isRealGps = false,
                    statusLabel = "Trung tâm TP.HCM (chưa cấp quyền GPS)"
                )
            )
            return
        }

        val fusedClient = runCatching {
            LocationServices.getFusedLocationProviderClient(context)
        }.getOrNull()

        if (fusedClient == null) {
            onResult(
                UserLocationState(
                    latitude = DEFAULT_LAT,
                    longitude = DEFAULT_LNG,
                    isRealGps = false,
                    statusLabel = "Trung tâm TP.HCM (mặc định)"
                )
            )
            return
        }

        val tokenSource = CancellationTokenSource()
        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    val distFromHcm = calculateDistanceKm(location.latitude, location.longitude, DEFAULT_LAT, DEFAULT_LNG)
                    if (distFromHcm > 80.0) {
                        onResult(
                            UserLocationState(
                                latitude = DEFAULT_LAT,
                                longitude = DEFAULT_LNG,
                                isRealGps = false,
                                statusLabel = "Trung tâm TP.HCM (mô phỏng khoảng cách)"
                            )
                        )
                    } else {
                        onResult(
                            UserLocationState(
                                latitude = location.latitude,
                                longitude = location.longitude,
                                isRealGps = true,
                                statusLabel = "Đã định vị GPS của bạn"
                            )
                        )
                    }
                } else {
                    // Fallback to last known location if fresh fix is temporarily unavailable
                    fusedClient.lastLocation
                        .addOnSuccessListener { lastLoc ->
                            if (lastLoc != null) {
                                val distFromHcm = calculateDistanceKm(lastLoc.latitude, lastLoc.longitude, DEFAULT_LAT, DEFAULT_LNG)
                                if (distFromHcm > 80.0) {
                                    onResult(
                                        UserLocationState(
                                            latitude = DEFAULT_LAT,
                                            longitude = DEFAULT_LNG,
                                            isRealGps = false,
                                            statusLabel = "Trung tâm TP.HCM (mô phỏng khoảng cách)"
                                        )
                                    )
                                } else {
                                    onResult(
                                        UserLocationState(
                                            latitude = lastLoc.latitude,
                                            longitude = lastLoc.longitude,
                                            isRealGps = true,
                                            statusLabel = "Vị trí GPS gần nhất"
                                        )
                                    )
                                }
                            } else {
                                onResult(
                                    UserLocationState(
                                        latitude = DEFAULT_LAT,
                                        longitude = DEFAULT_LNG,
                                        isRealGps = false,
                                        statusLabel = "Trung tâm TP.HCM (GPS chưa bật)"
                                    )
                                )
                            }
                        }
                        .addOnFailureListener {
                            onResult(
                                UserLocationState(
                                    latitude = DEFAULT_LAT,
                                    longitude = DEFAULT_LNG,
                                    isRealGps = false,
                                    statusLabel = "Trung tâm TP.HCM (mặc định)"
                                )
                            )
                        }
                }
            }
            .addOnFailureListener {
                onResult(
                    UserLocationState(
                        latitude = DEFAULT_LAT,
                        longitude = DEFAULT_LNG,
                        isRealGps = false,
                        statusLabel = "Trung tâm TP.HCM (mặc định)"
                    )
                )
            }
    }

    /**
     * Calculates distance in kilometers between two coordinates using
     * android.location.Location.distanceBetween(), rounded to 1 decimal place (e.g. 1.2).
     */
    fun calculateDistanceKm(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
    ): Double {
        if (!startLat.isFinite() || !startLng.isFinite() || !endLat.isFinite() || !endLng.isFinite()) {
            return 0.0
        }
        val safeStartLat = startLat.coerceIn(-90.0, 90.0)
        val safeStartLng = startLng.coerceIn(-180.0, 180.0)
        val safeEndLat = endLat.coerceIn(-90.0, 90.0)
        val safeEndLng = endLng.coerceIn(-180.0, 180.0)
        if (safeStartLat == safeEndLat && safeStartLng == safeEndLng) return 0.0
        val results = FloatArray(1)
        val meters = runCatching {
            Location.distanceBetween(safeStartLat, safeStartLng, safeEndLat, safeEndLng, results)
            results[0].toDouble()
        }.getOrNull()

        val validMeters = if (meters != null && meters.isFinite() && meters > 0.0) {
            meters
        } else {
            // Pure-JVM fallback for local unit tests where Android Location stub is unmocked
            haversineMeters(safeStartLat, safeStartLng, safeEndLat, safeEndLng)
        }
        if (!validMeters.isFinite() || validMeters <= 0.0) return 0.0
        val km = validMeters / 1000.0
        return (km * 10.0).roundToInt() / 10.0
    }

    fun formatDistanceKm(distanceKm: Double): String {
        if (!distanceKm.isFinite() || distanceKm <= 0.0) return "0.0 km"
        val rounded = (distanceKm * 10.0).roundToInt() / 10.0
        return String.format(Locale.US, "%.1f km", rounded)
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = (sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)).coerceIn(0.0, 1.0)
        val c = 2 * atan2(sqrt(a), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return r * c
    }

    fun openGoogleMapsDirections(context: Context, lat: Double, lng: Double, label: String) {
        val navIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("google.navigation:q=$lat,$lng")
        ).apply {
            setPackage("com.google.android.apps.maps")
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val geoIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})")
        ).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
        ).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val launched = runCatching { context.startActivity(navIntent); true }.getOrDefault(false) ||
            runCatching { context.startActivity(geoIntent); true }.getOrDefault(false) ||
            runCatching { context.startActivity(webIntent); true }.getOrDefault(false)

        if (!launched) {
            Toast.makeText(context, "Địa chỉ: $label ($lat, $lng)", Toast.LENGTH_LONG).show()
        }
    }

    fun openPhoneDialer(context: Context, phoneNumber: String) {
        val clean = phoneNumber.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) return
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching { context.startActivity(intent); true }.getOrDefault(false)
        if (!launched) {
            Toast.makeText(context, "Số điện thoại sân: $phoneNumber", Toast.LENGTH_LONG).show()
        }
    }
}
