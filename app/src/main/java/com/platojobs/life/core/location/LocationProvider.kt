package com.platojobs.life.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class AppLocation(val latitude: Double, val longitude: Double)

/**
 * 基于系统 LocationManager 的定位封装，不依赖 Google Play Services。
 * 仅申请粗略/精确定位，未授权时静默降级。
 */
class LocationProvider(private val context: Context) {

    private val locationManager = context.getSystemService(LocationManager::class.java)

    fun hasPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(): Boolean = runCatching {
        locationManager.isLocationEnabled
    }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun lastKnown(): AppLocation? {
        if (!hasPermission()) return null
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        return providers.asSequence()
            .mapNotNull { provider -> runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull() }
            .filter { it.isUsable() }
            .maxByOrNull { it.time }
            ?.toAppLocation()
    }

    /**
     * 请求一次定位，8 秒超时；超时或不可用时返回 null，由调用方降级为默认城市。
     */
    @SuppressLint("MissingPermission")
    suspend fun requestCurrentLocation(): AppLocation? {
        if (!hasPermission() || !isLocationEnabled()) return lastKnown()
        lastKnown()?.let { return it }

        val provider = when {
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return null
        }

        return withTimeoutOrNull(TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        runCatching { locationManager.removeUpdates(this) }
                        if (continuation.isActive) continuation.resume(location.toAppLocation())
                    }

                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit

                    @Deprecated("Deprecated in API 29", ReplaceWith(""))
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                }
                runCatching {
                    locationManager.requestLocationUpdates(
                        provider, 0L, 0f, listener, Looper.getMainLooper()
                    )
                }.onFailure {
                    if (continuation.isActive) continuation.resume(null)
                }
                continuation.invokeOnCancellation {
                    runCatching { locationManager.removeUpdates(listener) }
                }
            }
        }
    }

    private fun Location.isUsable(): Boolean =
        latitude != 0.0 && longitude != 0.0 && System.currentTimeMillis() - time < 30 * 60_000L

    private fun Location.toAppLocation() = AppLocation(latitude, longitude)

    companion object {
        private const val TIMEOUT_MS = 8_000L

        /** Haversine 距离，单位米。 */
        fun distanceMeters(from: AppLocation, toLatitude: Double, toLongitude: Double): Int {
            val earthRadius = 6_371_000.0
            val dLat = Math.toRadians(toLatitude - from.latitude)
            val dLon = Math.toRadians(toLongitude - from.longitude)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(from.latitude)) * cos(Math.toRadians(toLatitude)) * sin(dLon / 2).pow(2)
            val c = 2 * asin(sqrt(a))
            return (earthRadius * c).toInt()
        }
    }
}
