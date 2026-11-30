package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.model.GeoCoordinates
import com.example.model.MapLayerMode
import com.example.ui.theme.LocalWeFriendColors

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun NearbyMapCard(
    currentGeo: GeoCoordinates?,
    mapLayerMode: MapLayerMode,
    onSelectLayer: (MapLayerMode) -> Unit,
    onRecenter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWeFriendColors.current
    var recenterTrigger by remember { mutableIntStateOf(0) }

    WeFriendSectionCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "WEFRIEND DISCOVERY",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = palette.mint
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Satellite · Nearby",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.text
                )
            }
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = palette.mint.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, palette.mint.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.mint)
                    )
                    Text(
                        text = if (currentGeo != null) "GPS ACTIVE" else "MAP PREVIEW",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.mint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MapLayerButton(
                label = "Satellite",
                icon = Icons.Filled.SatelliteAlt,
                active = mapLayerMode == MapLayerMode.SATELLITE,
                onClick = { onSelectLayer(MapLayerMode.SATELLITE) },
                modifier = Modifier.testTag("map_layer_satellite")
            )
            MapLayerButton(
                label = "Street",
                icon = Icons.Outlined.Map,
                active = mapLayerMode == MapLayerMode.STREET,
                onClick = { onSelectLayer(MapLayerMode.STREET) },
                modifier = Modifier.testTag("map_layer_street")
            )
            MapLayerButton(
                label = "Recenter",
                icon = Icons.Filled.MyLocation,
                active = false,
                onClick = {
                    recenterTrigger++
                    onRecenter()
                },
                modifier = Modifier.testTag("map_recenter_button")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (currentGeo != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, palette.line, RoundedCornerShape(18.dp))
                    .background(palette.surface2)
            ) {
                val htmlContent = remember(currentGeo.latitude, currentGeo.longitude, mapLayerMode, recenterTrigger) {
                    buildLeafletMapHtml(
                        lat = currentGeo.latitude,
                        lon = currentGeo.longitude,
                        isSatellite = mapLayerMode == MapLayerMode.SATELLITE
                    )
                }
                AndroidView(
                    factory = { context ->
                        WebView(context).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = WebViewClient()
                            loadDataWithBaseURL("https://wefriend.local/", htmlContent, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL("https://wefriend.local/", htmlContent, "text/html", "UTF-8", null)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .border(1.dp, palette.line, RoundedCornerShape(18.dp))
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.mint.copy(alpha = if (palette.isDark) 0.18f else 0.14f),
                                palette.surface2,
                                palette.background
                            )
                        )
                    )
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = "Map preview",
                        tint = palette.mint,
                        modifier = Modifier.size(38.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Your nearby map is ready",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tap “Use my location” above to load high-resolution satellite imagery around your current area.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (mapLayerMode == MapLayerMode.SATELLITE) "Satellite imagery" else "Street map",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = palette.mint
            )
            Text(
                text = "Attribution shown on map",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Your location is requested only when you tap “Use my location”. Map imagery is provided by Esri/ArcGIS or OpenStreetMap depending on the selected layer. Coordinates are sent to the map provider to display the map; this demo does not send them to WeFriend servers.",
            style = MaterialTheme.typography.bodySmall,
            color = palette.muted
        )
    }
}

@Composable
private fun MapLayerButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWeFriendColors.current
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (active) palette.mint else palette.surface2,
            contentColor = if (active) palette.buttonTextOnMint else palette.muted
        ),
        border = if (active) null else BorderStroke(1.dp, palette.line),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.size(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold)
        )
    }
}

private fun buildLeafletMapHtml(lat: Double, lon: Double, isSatellite: Boolean): String {
    val tileUrl = if (isSatellite) {
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}"
    } else {
        "https://tile.openstreetmap.org/{z}/{x}/{y}.png"
    }
    val attribution = if (isSatellite) {
        "Tiles &copy; Esri &mdash; Esri, Maxar, Earthstar Geographics"
    } else {
        "&copy; OpenStreetMap contributors"
    }
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
          <style>
            html, body, #map { margin:0; padding:0; width:100%; height:100%; background:#141a20; }
            .leaflet-control-attribution { background: rgba(8,13,13,0.82) !important; color: #d0d7d5 !important; font-size: 9px !important; }
            .leaflet-control-attribution a { color: #8ee6ca !important; }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <script>
            if (window.L) {
              var map = L.map('map', { zoomControl: true, preferCanvas: true }).setView([$lat, $lon], 16);
              L.tileLayer('$tileUrl', { maxZoom: 19, attribution: '$attribution' }).addTo(map);
              L.circleMarker([$lat, $lon], {
                radius: 8, color: '#07130f', weight: 3, fillColor: '#57d9b2', fillOpacity: 1
              }).addTo(map).bindPopup('Your current location');
            } else {
              document.getElementById('map').innerHTML = '<div style="color:#b7f5e2;padding:24px;font-family:sans-serif;text-align:center;">GPS Active: ${String.format("%.4f", lat)}, ${String.format("%.4f", lon)}</div>';
            }
          </script>
        </body>
        </html>
    """.trimIndent()
}
