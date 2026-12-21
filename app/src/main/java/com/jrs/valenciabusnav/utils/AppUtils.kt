package com.jrs.valenciabusnav.utils

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.compose.ui.graphics.Color


import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.jrs.valenciabusnav.data.local.RouteEntity
import com.jrs.valenciabusnav.data.local.StopEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File

object AppUtils {

    fun findActivity(context: Context): Activity? {
        var ctx = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return ctx as? Activity
    }

    fun isNetworkAvailable(context: Context): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val actNw = connectivityManager.getNetworkCapabilities(network) ?: return false
        return when {
            actNw.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
            actNw.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
            actNw.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
            else -> false
        }
    }

    fun openPlayStoreSubscriptions(context: Context) {
        val packageName = context.packageName
        val sku = "premium_mensual"
        val url =
            "https://play.google.com/store/account/subscriptions?package=$packageName&sku=$sku"

        val intent = Intent(Intent.ACTION_VIEW).apply {
            data = Uri.parse(url)
            setPackage("com.android.vending")
        }

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            context.startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(url)
                )
            )
        }
    }

    fun shareApp(context: Context) {
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(
                Intent.EXTRA_TEXT,
                "¡Prueba Valencia Bus Nav! Aplicación de transporte urbano de Valencia. https://play.google.com/store/apps/details?id=${context.packageName}"
            )
            type = "text/plain"
        }
        val shareIntent = Intent.createChooser(sendIntent, null)
        context.startActivity(shareIntent)
    }

    fun sendFeedbackEmail(context: Context) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:exhowi72@gmail.com")
            putExtra(Intent.EXTRA_SUBJECT, "Consulta de Valencia Bus Nav")
        }
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(
                context,
                "No se encontró ninguna aplicación de correo",
                Toast.LENGTH_SHORT
            ).show()
        }
    }



    fun formatHeadsign(text: String?): String? {
        if (text == null) return null
        return text.split(Regex("""[\s\-/]+""")).filter { part -> part.isNotBlank() }
            .joinToString(" ") { word ->
                word.lowercase().replaceFirstChar { char -> char.uppercase() }
            }
    }

    fun handleNavigationToggle(
        isNavigationMode: Boolean,
        isCameraLocked: Boolean,
        context: Context,
        scope: CoroutineScope,
        cameraPositionState: CameraPositionState,
        onModeChange: (Boolean) -> Unit,
        onLockChange: (Boolean) -> Unit,
        onUserPosChange: (LatLng) -> Unit
    ) {
        if (!isNavigationMode) {
            onModeChange(true)
            onLockChange(true)
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            try {
                fusedClient.lastLocation.addOnSuccessListener { loc ->
                    loc?.let {
                        val userPos = LatLng(it.latitude, it.longitude)
                        onUserPosChange(userPos)
                        scope.launch {
                            cameraPositionState.move(
                                CameraUpdateFactory.newLatLngZoom(
                                    userPos,
                                    18f
                                )
                            )
                        }
                    }
                }
            } catch (e: SecurityException) {
                Log.e("AppUtils", "Location permission missing during toggle", e)
            }
        } else {
            if (!isCameraLocked) onLockChange(true) else {
                onModeChange(false)
                onLockChange(false)
            }
        }
    }

    fun getDistanceSq(pos: LatLng, line: List<LatLng>): Double {
        if (line.isEmpty()) return Double.MAX_VALUE
        var min = Double.MAX_VALUE
        for (p in line) {
            val dLat = pos.latitude - p.latitude
            val dLon = pos.longitude - p.longitude
            val dist = dLat * dLat + dLon * dLon
            if (dist < min) min = dist
        }
        return min
    }

    fun calculateBearingAlongLine(userPos: LatLng, line: List<LatLng>): Float {
        if (line.size < 2) return 0f
        var minDistanceSq = Double.MAX_VALUE
        var closestIdx = 0
        for (i in line.indices) {
            val p = line[i]
            val dLat = userPos.latitude - p.latitude
            val dLon = userPos.longitude - p.longitude
            val distSq = dLat * dLat + dLon * dLon
            if (distSq < minDistanceSq) {
                minDistanceSq = distSq
                closestIdx = i
            }
        }

        var targetIdx = closestIdx
        var accumDist = 0.0
        for (i in closestIdx until line.size - 1) {
            val p1 = line[i]
            val p2 = line[i + 1]
            val d = LocationUtils.distanceBetween(p1, p2)
            accumDist += d
            targetIdx = i + 1
            if (accumDist > 20.0) break
        }

        val target = line[targetIdx]

        return if (targetIdx > closestIdx) {
            LocationUtils.bearingBetween(userPos, target)
        } else if (closestIdx > 0) {
            LocationUtils.bearingBetween(line[closestIdx - 1], line[closestIdx])
        } else {
            0f
        }
    }
}
