package ua.kpi.practical_work_1.pr4

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun OsmStationMap(
    stations: List<ThermalStation>,
    selectedStationId: Int?,
    onStationSelected: (Int) -> Unit,
    userLocation: Pair<Double, Double>? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val mapView = remember {
        Configuration.getInstance().userAgentValue = context.packageName
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(6.2)
            controller.setCenter(GeoPoint(49.2, 31.4))
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose { mapView.onPause() }
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier,
        update = { map ->
            map.overlays.clear()

            var selectedMarker: Marker? = null
            var targetPoint: GeoPoint? = null

            stations.forEach { st ->
                val point = GeoPoint(st.latitude, st.longitude)
                val marker = Marker(map).apply {
                    position = point
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = st.name
                    snippet = "${st.type} • ${st.powerMw} МВт • ${if (st.isActive) "активна" else "на ремонті"}"
                    setOnMarkerClickListener { m, _ ->
                        m.showInfoWindow()
                        onStationSelected(st.id)
                        true
                    }
                }
                map.overlays.add(marker)
                if (st.id == selectedStationId) {
                    selectedMarker = marker
                    targetPoint = point
                }
            }

            userLocation?.let { (lat, lon) ->
                val userPoint = GeoPoint(lat, lon)
                val userMarker = Marker(map).apply {
                    position = userPoint
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    title = "Ви тут (GPS)"
                    snippet = "Координати: %.4f, %.4f".format(lat, lon)
                }
                map.overlays.add(userMarker)
                if (targetPoint == null) {
                    targetPoint = userPoint
                }
            }

            targetPoint?.let { pt ->
                map.controller.animateTo(pt)
                if (map.zoomLevelDouble < 7.5) {
                    map.controller.setZoom(8.0)
                }
            }
            selectedMarker?.showInfoWindow()
            map.invalidate()
        }
    )
}