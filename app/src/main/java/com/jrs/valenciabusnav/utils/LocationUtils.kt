package com.jrs.valenciabusnav.utils

import android.location.Location
import com.google.android.gms.maps.model.LatLng

object LocationUtils {

    /**
     * Distancia entre dos puntos en metros usando el motor nativo de Android.
     */
    fun distanceBetween(a: LatLng, b: LatLng): Double {
        val results = FloatArray(1)
        Location.distanceBetween(a.latitude, a.longitude, b.latitude, b.longitude, results)
        return results[0].toDouble()
    }

    /**
     * Calcula el rumbo (bearing) inicial desde un punto a otro en grados.
     */
    fun bearingBetween(from: LatLng, to: LatLng): Float {
        val locFrom = Location("").apply {
            latitude = from.latitude
            longitude = from.longitude
        }
        val locTo = Location("").apply {
            latitude = to.latitude
            longitude = to.longitude
        }
        return (locFrom.bearingTo(locTo) + 360) % 360
    }
}
