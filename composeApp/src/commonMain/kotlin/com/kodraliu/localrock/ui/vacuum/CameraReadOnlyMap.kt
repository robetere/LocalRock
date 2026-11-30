package com.kodraliu.localrock.ui.vacuum

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.kodraliu.localrock.shared.vacuum.map.ParsedMap

internal const val CAMERA_MAP_DEFAULT_TILT = 45f
internal const val CAMERA_MAP_TILT_STEP = 15f
internal fun cameraMapTilt(current: Float, delta: Float): Float =
    (current + delta).coerceIn(MAP_3D_MIN_TILT, MAP_3D_MAX_TILT)

internal fun cameraMapYaw(current: Float, delta: Float): Float =
    ((current + delta) % 360f + 360f) % 360f

/** Owned by the cockpit, not a particular layout or renderer instance. */
internal class CameraMapViewState {
    var is3D by mutableStateOf(false)
    var yaw by mutableStateOf(0f)
    var tilt by mutableStateOf(CAMERA_MAP_DEFAULT_TILT)
    val viewport = LiveMapViewport()
}

/** Read-only map. Rotation, tilt and framing are view operations, not robot commands. */
@Composable
internal fun CameraReadOnlyMap(map: ParsedMap?, floor: Int, modifier: Modifier, state: CameraMapViewState) {
    val is3D = state.is3D
    val yaw = state.yaw
    val tilt = state.tilt
    val viewport = state.viewport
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
                onClick = { state.is3D = !is3D },
                label = { Text("3D") },
                enabled = map != null,
            )
            if (is3D) {
                // Compact controls remain usable even when multi-touch is unreliable.
                IconButton(onClick = { state.yaw = cameraMapYaw(state.yaw, 45f) }, enabled = map != null) {
                    Icon(Icons.Default.RotateRight, "Rotate 3D map 45 degrees", tint = Color.White)
                }
                TextButton(
                    onClick = { state.tilt = cameraMapTilt(state.tilt, CAMERA_MAP_TILT_STEP) },
                    enabled = map != null && tilt < MAP_3D_MAX_TILT,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) { Text("Tilt +", style = MaterialTheme.typography.labelSmall) }
                TextButton(
                    onClick = { state.tilt = cameraMapTilt(state.tilt, -CAMERA_MAP_TILT_STEP) },
                    enabled = map != null && tilt > MAP_3D_MIN_TILT,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) { Text("Tilt −", style = MaterialTheme.typography.labelSmall) }
            }
            TextButton(onClick = { viewport.reset() }, enabled = map != null,
                contentPadding = PaddingValues(horizontal = 4.dp)) { Text("Fit") }
        }
        Box(
            Modifier.fillMaxWidth().weight(1f),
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
                onYawBy = { state.yaw = cameraMapYaw(state.yaw, it) },
                tiltDegrees = tilt,
                onTiltBy = { state.tilt = cameraMapTilt(state.tilt, it) },
                modifier = Modifier.fillMaxSize(),
                viewportScope = floor,
                providedMapViewport = viewport,
                cameraReadOnlyFit = true,
            )
        }
    }
}
