package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.AbyssalBg
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.TealBorder
import com.example.ui.theme.TealSurface
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

/**
 * Color matrix that inverts standard light OpenStreetMap tiles into a cohesive
 * dark marine teal palette matching the cockpit UI.
 */
private fun createDarkTealTileFilter(): ColorMatrixColorFilter {
    val invert = ColorMatrix(
        floatArrayOf(
            -0.88f, 0f, 0f, 0f, 224f,
            0f, -0.78f, 0f, 0f, 222f,
            0f, 0f, -0.72f, 0f, 228f,
            0f, 0f, 0f, 1f, 0f,
        )
    )
    return ColorMatrixColorFilter(invert)
}

@Composable
fun OsmRouteMap(
    routePoints: List<GeoPoint>,
    currentLocation: GeoPoint?,
    darkTiles: Boolean,
    onToggleDarkTiles: (() -> Unit)? = null,
    autoCenter: Boolean = true,
    fitRouteBounds: Boolean = false,
    allowScrollParentIntercept: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCenteredOnce by remember { mutableStateOf(false) }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.0
            maxZoomLevel = 19.5
            controller.setZoom(15.5)
            // Fallback pleasant neutral world view until GPS lock
            controller.setCenter(GeoPoint(23.8103, 90.4125))
            setOnTouchListener { v, event ->
                if (!allowScrollParentIntercept) {
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                false
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    val riderDot = remember(context) {
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setSize(40, 40)
            setColor(AndroidColor.parseColor("#00E5FF"))
            setStroke(8, AndroidColor.parseColor("#6600E5FF"))
        }
    }
    val startDot = remember(context) {
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setSize(28, 28)
            setColor(AndroidColor.parseColor("#22E58B"))
            setStroke(5, AndroidColor.parseColor("#061114"))
        }
    }
    val endDot = remember(context) {
        GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setSize(28, 28)
            setColor(AndroidColor.parseColor("#FF5C5C"))
            setStroke(5, AndroidColor.parseColor("#061114"))
        }
    }

    val darkFilter = remember { createDarkTealTileFilter() }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
    ) {
        AndroidView(
            factory = { mapView },
            update = { view ->
                view.overlayManager.tilesOverlay.setColorFilter(if (darkTiles) darkFilter else null)
                view.overlayManager.tilesOverlay.loadingBackgroundColor =
                    AndroidColor.parseColor(if (darkTiles) "#061114" else "#122932")
                view.overlayManager.tilesOverlay.loadingLineColor =
                    AndroidColor.parseColor("#1E4452")

                // Rebuild route & markers cleanly
                view.overlays.clear()

                if (routePoints.size >= 2) {
                    val glowLine = Polyline().apply {
                        setPoints(routePoints)
                        outlinePaint.apply {
                            color = AndroidColor.parseColor("#5500E5FF")
                            strokeWidth = 20f
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                            isAntiAlias = true
                        }
                    }
                    val routeLine = Polyline().apply {
                        setPoints(routePoints)
                        outlinePaint.apply {
                            color = AndroidColor.parseColor("#00E5FF")
                            strokeWidth = 9f
                            strokeCap = Paint.Cap.ROUND
                            strokeJoin = Paint.Join.ROUND
                            isAntiAlias = true
                        }
                    }
                    view.overlays.add(glowLine)
                    view.overlays.add(routeLine)

                    if (fitRouteBounds) {
                        val startMarker = Marker(view).apply {
                            position = routePoints.first()
                            icon = startDot
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            title = "Start"
                        }
                        val endMarker = Marker(view).apply {
                            position = routePoints.last()
                            icon = endDot
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            title = "Finish"
                        }
                        view.overlays.add(startMarker)
                        view.overlays.add(endMarker)
                    }
                }

                if (currentLocation != null && !fitRouteBounds) {
                    val marker = Marker(view).apply {
                        position = currentLocation
                        icon = riderDot
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = "Current position"
                    }
                    view.overlays.add(marker)
                }

                if (fitRouteBounds && routePoints.size >= 2 && !hasCenteredOnce) {
                    val box = BoundingBox.fromGeoPoints(routePoints)
                    view.post {
                        runCatching {
                            view.zoomToBoundingBox(box, false, 80)
                        }
                    }
                    hasCenteredOnce = true
                } else if (!fitRouteBounds && currentLocation != null && (autoCenter || !hasCenteredOnce)) {
                    if (!hasCenteredOnce) {
                        view.controller.setZoom(16.0)
                        view.controller.setCenter(currentLocation)
                        hasCenteredOnce = true
                    } else if (autoCenter) {
                        view.controller.animateTo(currentLocation)
                    }
                }

                view.invalidate()
            },
            modifier = Modifier.fillMaxSize(),
        )

        // OSM attribution pill
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp),
            shape = CircleShape,
            color = AbyssalBg.copy(alpha = 0.78f),
            border = BorderStroke(1.dp, TealBorder.copy(alpha = 0.5f)),
        ) {
            Text(
                text = "© OpenStreetMap",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }

        // Map floating controls (re-center & tile theme toggle)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onToggleDarkTiles != null) {
                Surface(
                    shape = CircleShape,
                    color = TealSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, TealBorder),
                ) {
                    IconButton(
                        onClick = onToggleDarkTiles,
                        modifier = Modifier.testTag("map_toggle_theme_button"),
                    ) {
                        Icon(
                            imageVector = if (darkTiles) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle map style",
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            if (currentLocation != null || routePoints.size >= 2) {
                Surface(
                    shape = CircleShape,
                    color = TealSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, TealBorder),
                ) {
                    IconButton(
                        onClick = {
                            if (fitRouteBounds && routePoints.size >= 2) {
                                val box = BoundingBox.fromGeoPoints(routePoints)
                                runCatching { mapView.zoomToBoundingBox(box, true, 80) }
                            } else if (currentLocation != null) {
                                mapView.controller.setZoom(16.5)
                                mapView.controller.animateTo(currentLocation)
                            }
                        },
                        modifier = Modifier.testTag("map_recenter_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = "Center map on rider",
                            tint = ElectricCyan,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
