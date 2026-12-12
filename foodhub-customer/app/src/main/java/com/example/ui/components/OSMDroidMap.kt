package com.example.ui.components

import android.content.Context
import android.preference.PreferenceManager
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

@Composable
fun OSMDroidMap(
    modifier: Modifier = Modifier,
    initialLat: Double = 12.9716, // Bangalore default
    initialLng: Double = 77.5946,
    isTrackingMode: Boolean = false,
    onLocationSelected: (Double, Double) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    
    // Initialize OSMDroid configuration
    LaunchedEffect(Unit) {
        Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context))
        Configuration.getInstance().userAgentValue = context.packageName
    }

    var marker: Marker? by remember { mutableStateOf(null) }
    
    AndroidView(
        factory = { ctx ->
            MapView(ctx).apply {
                setMultiTouchControls(true)
                controller.setZoom(15.0)
                controller.setCenter(GeoPoint(initialLat, initialLng))
                
                // Prevent parent Compose scroll view from intercepting touches on the map
                setOnTouchListener { view, event ->
                    view.parent?.requestDisallowInterceptTouchEvent(true)
                    false // Return false to let the map handle the actual touch event
                }
                
                // Set initial marker
                val initialMarker = Marker(this).apply {
                    position = GeoPoint(initialLat, initialLng)
                    title = if (isTrackingMode) "Delivery Partner" else "Selected Location"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    if (isTrackingMode) {
                        try {
                            val iconDrawable = androidx.core.content.ContextCompat.getDrawable(ctx, com.example.R.drawable.ic_bike)
                            if (iconDrawable != null) {
                                setIcon(iconDrawable)
                            }
                        } catch (e: Exception) {
                            // Fallback to default if not found
                        }
                    }
                }
                overlays.add(initialMarker)
                marker = initialMarker
                
                if (!isTrackingMode) {
                    // Add map events overlay to detect taps only if NOT in tracking mode
                    val mapEventsReceiver = object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                            p?.let {
                                marker?.position = it
                                invalidate()
                                onLocationSelected(it.latitude, it.longitude)
                            }
                            return true
                        }
                        override fun longPressHelper(p: GeoPoint?): Boolean {
                            return false
                        }
                    }
                    overlays.add(MapEventsOverlay(mapEventsReceiver))
                }
            }
        },
        update = { mapView ->
            if (isTrackingMode) {
                marker?.let { m ->
                    val newPos = GeoPoint(initialLat, initialLng)
                    if (m.position.latitude != newPos.latitude || m.position.longitude != newPos.longitude) {
                        m.position = newPos
                        mapView.controller.animateTo(newPos)
                        mapView.invalidate()
                    }
                }
            }
        },
        modifier = modifier
    )
}
