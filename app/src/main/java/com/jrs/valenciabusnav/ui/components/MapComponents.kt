package com.jrs.valenciabusnav.ui.components

import android.graphics.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.PolyUtil
import com.google.maps.android.SphericalUtil
import com.google.maps.android.compose.GoogleMapComposable
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerComposable
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberMarkerState
import com.jrs.valenciabusnav.data.local.StopEntity
import com.jrs.valenciabusnav.ui.MapUiState
import com.jrs.valenciabusnav.ui.TravelDirection

private enum class StopType { START, END, REGULAR }
private data class ProcessedStop(
    val id: String,
    val pos: LatLng,
    val title: String,
    val snippet: String,
    val type: StopType
)

@Composable
@GoogleMapComposable
fun BusMapContent(
    outboundPoints: List<LatLng>,
    inboundPoints: List<LatLng>,
    outboundStops: List<StopEntity>,
    inboundStops: List<StopEntity>,
    travelDirection: TravelDirection,
    isNavigationMode: Boolean,
    lastUserPos: LatLng?,
    navMarkerState: MarkerState,
    outboundColor: Color,
    inboundColor: Color,
    mapUiState: MapUiState
) {
    val outIcon = rememberBusIcon(outboundColor, mapUiState.stopIconSize)
    val inIcon = rememberBusIcon(inboundColor, mapUiState.stopIconSize)

    val startIcon =
        remember { BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE) }
    val endIcon =
        remember { BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED) }

    val processedOut = remember(outboundStops, travelDirection) {
        if (travelDirection == TravelDirection.IDA || travelDirection == TravelDirection.AMBOS) {
            outboundStops.mapIndexed { i, stop ->
                val type = when (i) {
                    0 -> StopType.START
                    outboundStops.size - 1 -> StopType.END
                    else -> StopType.REGULAR
                }
                val prefix = when (type) {
                    StopType.START -> "[Inicio] "
                    StopType.END -> "[Final] "
                    else -> ""
                }
                ProcessedStop(
                    stop.stopId,
                    LatLng(stop.stopLat, stop.stopLon),
                    "$prefix${stop.stopName}",
                    "ID: ${stop.stopId}",
                    type
                )
            }
        } else emptyList()
    }

    val processedIn = remember(inboundStops, travelDirection) {
        if (travelDirection == TravelDirection.VUELTA || travelDirection == TravelDirection.AMBOS) {
            inboundStops.mapIndexed { i, stop ->
                val type = when (i) {
                    0 -> StopType.START
                    inboundStops.size - 1 -> StopType.END
                    else -> StopType.REGULAR
                }
                val prefix = when (type) {
                    StopType.START -> "[Inicio] "
                    StopType.END -> "[Final] "
                    else -> ""
                }
                ProcessedStop(
                    stop.stopId,
                    LatLng(stop.stopLat, stop.stopLon),
                    "$prefix${stop.stopName}",
                    "ID: ${stop.stopId}",
                    type
                )
            }
        } else emptyList()
    }

    if (travelDirection == TravelDirection.IDA || travelDirection == TravelDirection.AMBOS) {
        EnhancedPolyline(
            points = outboundPoints,
            color = outboundColor,
            lineWidth = mapUiState.lineWidth,
            showArrows = mapUiState.showArrows,
            zIndex = 0f
        )
        for (stop in processedOut) {
            val icon = when (stop.type) {
                StopType.START -> startIcon
                StopType.END -> endIcon
                else -> outIcon
            }
            val anchor =
                if (stop.type == StopType.REGULAR) Offset(0.5f, 0.5f) else Offset(0.5f, 1.0f)

            val markerState = rememberMarkerState(key = stop.id, position = stop.pos)

            LaunchedEffect(mapUiState.stopToShowInfo) {
                if (stop.id == mapUiState.stopToShowInfo) {
                    markerState.showInfoWindow()
                } else {
                    markerState.hideInfoWindow()
                }
            }

            Marker(
                state = markerState,
                icon = icon,
                title = stop.title,
                snippet = stop.snippet,
                anchor = anchor,
                zIndex = if (stop.type != StopType.REGULAR) 2f else 1f,
                visible = true
            )
        }
    }
    if (travelDirection == TravelDirection.VUELTA || travelDirection == TravelDirection.AMBOS) {
        EnhancedPolyline(
            points = inboundPoints,
            color = inboundColor,
            lineWidth = mapUiState.lineWidth,
            showArrows = mapUiState.showArrows,
            zIndex = 0f
        )
        for (stop in processedIn) {
            val icon = when (stop.type) {
                StopType.START -> startIcon
                StopType.END -> endIcon
                else -> inIcon
            }
            val anchor =
                if (stop.type == StopType.REGULAR) Offset(0.5f, 0.5f) else Offset(0.5f, 1.0f)

            val markerState = rememberMarkerState(key = stop.id, position = stop.pos)

            LaunchedEffect(mapUiState.stopToShowInfo) {
                if (stop.id == mapUiState.stopToShowInfo) {
                    markerState.showInfoWindow()
                } else {
                    markerState.hideInfoWindow()
                }
            }

            Marker(
                state = markerState,
                icon = icon,
                title = stop.title,
                snippet = stop.snippet,
                anchor = anchor,
                zIndex = if (stop.type != StopType.REGULAR) 2f else 1f,
                visible = true
            )
        }
    }

    if (isNavigationMode && lastUserPos != null) {
        MarkerComposable(
            state = navMarkerState,
            anchor = Offset(0.5f, 0.5f),
            rotation = 0f,
            zIndex = 100f,
            flat = false
        ) {
            NavigationPointer()
        }
    }
}

@Composable
fun EnhancedPolyline(
    points: List<LatLng>,
    color: Color,
    lineWidth: Float,
    showArrows: Boolean,
    zIndex: Float = 0f
) {
    Polyline(
        points = points,
        color = color,
        width = lineWidth,
        zIndex = zIndex
    )

    if (showArrows && points.size >= 2) {
        val arrowData = remember(points) {
            calculateArrows(PolyUtil.simplify(points, 1.0), 200.0)
        }
        val arrowIcon = rememberArrowIcon(color, lineWidth)

        arrowData.forEach { data ->
            Marker(
                state = rememberMarkerState(
                    key = "arrow_${points.hashCode()}_${data.position.latitude}_${data.position.longitude}",
                    position = data.position
                ),
                icon = arrowIcon,
                rotation = data.heading,
                flat = true,
                anchor = Offset(0.5f, 0.5f),
                zIndex = zIndex + 1f,
                onClick = { true }
            )
        }
    }
}

data class ArrowData(val position: LatLng, val heading: Float)

fun calculateArrows(points: List<LatLng>, intervalMeters: Double): List<ArrowData> {
    if (points.size < 2) return emptyList()
    val arrows = mutableListOf<ArrowData>()

    val totalDistance = SphericalUtil.computeLength(points)
    var currentDistance = intervalMeters

    while (currentDistance < totalDistance) {
        val pos = interpolateOnPath(points, currentDistance)
        if (pos != null) {
            val nextPos = interpolateOnPath(points, currentDistance + 1.0) ?: pos
            val heading = SphericalUtil.computeHeading(pos, nextPos).toFloat()
            arrows.add(ArrowData(pos, heading))
        }
        currentDistance += intervalMeters
    }
    return arrows
}

fun interpolateOnPath(path: List<LatLng>, distance: Double): LatLng? {
    var accumulatedDistance = 0.0
    for (i in 0 until path.size - 1) {
        val segmentDist = SphericalUtil.computeDistanceBetween(path[i], path[i + 1])
        if (accumulatedDistance + segmentDist >= distance) {
            val segmentFraction = (distance - accumulatedDistance) / segmentDist
            return SphericalUtil.interpolate(path[i], path[i + 1], segmentFraction)
        }
        accumulatedDistance += segmentDist
    }
    return path.lastOrNull()
}

@Composable
fun rememberArrowIcon(color: Color, lineWidth: Float): BitmapDescriptor {
    val density = LocalDensity.current
    return remember(color, lineWidth, density) {
        val sizePx = (lineWidth * 2.5f).coerceAtLeast(40f)
        val bitmap = createBitmap(sizePx.toInt(), sizePx.toInt())
        val canvas = androidx.compose.ui.graphics.Canvas(Canvas(bitmap))

        CanvasDrawScope().draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = canvas,
            size = Size(sizePx, sizePx)
        ) {
            val path = Path().apply {
                moveTo(sizePx / 2f, sizePx * 0.1f)
                lineTo(sizePx * 0.9f, sizePx * 0.9f)
                lineTo(sizePx / 2f, sizePx * 0.7f)
                lineTo(sizePx * 0.1f, sizePx * 0.9f)
                close()
            }

            drawPath(
                path = path,
                color = Color.White,
                style = Stroke(width = sizePx * 0.15f)
            )
            drawPath(
                path = path,
                color = color
            )
        }
        BitmapDescriptorFactory.fromBitmap(bitmap)
    }
}

@Composable
fun rememberBusIcon(color: Color, sizeDp: Float): BitmapDescriptor {
    val density = LocalDensity.current
    val painter = rememberVectorPainter(Icons.Default.DirectionsBus)
    return remember(color, sizeDp, density) {
        val sizePx = with(density) { sizeDp.dp.toPx() }
        val iconSizePx = sizePx * 0.66f
        val strokeWidthPx = sizePx * 0.08f
        val bitmap = createBitmap(sizePx.toInt(), sizePx.toInt())
        CanvasDrawScope().draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = androidx.compose.ui.graphics.Canvas(Canvas(bitmap)),
            size = Size(sizePx, sizePx)
        ) {
            drawCircle(color = Color.White, radius = sizePx / 2f)
            drawCircle(
                color = color,
                radius = (sizePx - strokeWidthPx) / 2f,
                style = Stroke(width = strokeWidthPx)
            )
            val offset = (sizePx - iconSizePx) / 2f
            inset(offset) {
                with(painter) {
                    draw(
                        size = Size(iconSizePx, iconSizePx),
                        colorFilter = ColorFilter.tint(color)
                    )
                }
            }
        }
        BitmapDescriptorFactory.fromBitmap(bitmap)
    }
}

@Composable
fun NavigationPointer() {
    Surface(
        modifier = Modifier.size(50.dp),
        shape = CircleShape,
        color = Color.White,
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier.padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.size(45.dp),
                shape = CircleShape,
                color = Color(0xFF4285F4)
            ) {
                Icon(
                    imageVector = Icons.Default.Navigation,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(8.dp),
                    tint = Color.White
                )
            }
        }
    }
}
