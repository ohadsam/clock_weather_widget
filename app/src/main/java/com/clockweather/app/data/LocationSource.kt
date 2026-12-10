package com.clockweather.app.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager

/** Last known coarse position, only when the user granted the permission. Never starts location updates. */
object LocationSource {
    fun granted(ctx: Context): Boolean =
        ctx.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @Suppress("MissingPermission")
    fun last(ctx: Context): Pair<Double, Double>? {
        if (!granted(ctx)) return null
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val best = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time } ?: return null
        remember(ctx, best.latitude, best.longitude)
        return best.latitude to best.longitude
    }

    private fun remember(ctx: Context, lat: Double, lon: Double) {
        ctx.getSharedPreferences("location", Context.MODE_PRIVATE).edit().putFloat("lat", lat.toFloat()).putFloat("lon", lon.toFloat()).apply()
    }

    /** Live last-known position, else the last one we saw (kept on the phone only, used so times stay right when the fix is momentarily missing). */
    fun lastOrSaved(ctx: Context): Pair<Double, Double>? {
        last(ctx)?.let { return it }
        val p = ctx.getSharedPreferences("location", Context.MODE_PRIVATE)
        if (!p.contains("lat")) return null
        return p.getFloat("lat", 0f).toDouble() to p.getFloat("lon", 0f).toDouble()
    }
}
