package com.kodraliu.localrock.ui.vacuum

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kodraliu.localrock.shared.vacuum.map.ParsedMap

internal const val CAMERA_MAP_DEFAULT_TILT = 45f
internal const val CAMERA_MAP_TILT_STEP = 15f
internal fun cameraMapTilt(current: Float, delta: Float): Float =
    (current + delta).coerceIn(MAP_3D_MIN_TILT, MAP_3D_MAX_TILT)

internal fun cameraMapYaw(current: Float, delta: Float): Float =
    ((current + delta) % 360f + 360f) % 360f

/** Read-only map. Rotation, tilt and framing are view operations, not robot commands. */
@Composable
internal fun CameraReadOnlyMap(map: ParsedMap?, floor: Int, modifier: Modifier, sidePadding: Dp) {
    var is3D by rememberSaveable { mutableStateOf(false) }
    var yaw by rememberSaveable { mutableStateOf(0f) }
    var tilt by rememberSaveable { mutableStateOf(CAMERA_MAP_DEFAULT_TILT) }
    // Zoom and pan are relative to the framed map. A fold/unfold or controller
    // change must not recreate this viewport while the map is still displayed.
    val viewport = remember { LiveMapViewport() }
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(if (is3D) "Map" else "Last map · read-only", Modifier.weight(1f),
                color = Color.LightGray, style = MaterialTheme.typography.labelSmall,
                maxLines = 1)
            FilterChip(
                selected = is3D,
                onClick = { is3D = !is3D },
                label = { Text("3D") },
                enabled = map != null,
            )
            if (is3D) {
                // Compact controls remain usable even when multi-touch is unreliable.
                IconButton(onClick = { yaw = cameraMapYaw(yaw, 45f) }, enabled = map != null) {
                    Icon(Icons.Default.RotateRight, "Rotate 3D map 45 degrees", tint = Color.White)
                }
                TextButton(
                    onClick = { tilt = cameraMapTilt(tilt, CAMERA_MAP_TILT_STEP) },
                    enabled = map != null && tilt < MAP_3D_MAX_TILT,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) { Text("Tilt +", style = MaterialTheme.typography.labelSmall) }
                TextButton(
                    onClick = { tilt = cameraMapTilt(tilt, -CAMERA_MAP_TILT_STEP) },
                    enabled = map != null && tilt > MAP_3D_MIN_TILT,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) { Text("Tilt −", style = MaterialTheme.typography.labelSmall) }
            }
            IconButton(
                onClick = { yaw = 0f; tilt = CAMERA_MAP_DEFAULT_TILT; viewport.reset() },
                enabled = map != null,
            ) { Icon(Icons.Default.Refresh, "Reset map view", tint = Color.White) }
        }
        Box(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = sidePadding),
            contentAlignment = Alignment.Center,
        ) {
            if (map == null) Text("Map unavailable", color = Color.White)
            else VacuumMapImage(
                map = map,
                selectedRoomIds = emptyList(),
                onRoomTap = {},
                onObstacleTap = {},
                is3D = is3D,
                yawDegrees = if (is3D) yaw else 0f,
                onYawBy = { yaw = cameraMapYaw(yaw, it) },
                tiltDegrees = tilt,
                onTiltBy = { tilt = cameraMapTilt(tilt, it) },
                modifier = Modifier.fillMaxSize(),
                viewportScope = floor,
                providedMapViewport = viewport,
                cameraReadOnlyFit = true,
            )
        }
    }
}
