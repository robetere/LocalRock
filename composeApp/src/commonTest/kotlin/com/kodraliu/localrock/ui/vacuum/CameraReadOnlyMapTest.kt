package com.kodraliu.localrock.ui.vacuum

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import androidx.compose.ui.geometry.Offset
import kotlin.math.sqrt

class CameraReadOnlyMapTest {
    @Test fun cameraMapStartsAtVisibleTilt() {
        assertTrue(CAMERA_MAP_DEFAULT_TILT > MAP_3D_MIN_TILT)
        assertTrue(squashForTilt(CAMERA_MAP_DEFAULT_TILT) < 1f)
    }

    @Test fun tiltControlsRespectRendererLimits() {
        assertEquals(MAP_3D_MAX_TILT, cameraMapTilt(70f, CAMERA_MAP_TILT_STEP))
        assertEquals(MAP_3D_MIN_TILT, cameraMapTilt(5f, -CAMERA_MAP_TILT_STEP))
        assertEquals(60f, cameraMapTilt(CAMERA_MAP_DEFAULT_TILT, CAMERA_MAP_TILT_STEP))
    }

    @Test fun projectedFitContainsFloorAndWallCornersOnEveryViewport() {
        for ((w, h) in listOf(360f to 480f, 700f to 600f, 900f to 340f, 320f to 180f)) {
            for (yaw in listOf(0f, 45f, 90f, 137f, 270f)) {
                for (tilt in listOf(0f, 45f, 75f)) {
                    val squash = squashForTilt(tilt)
                    val wall = 70f
                    val k = cameraProjectedFit(w, h, 400f, 300f, yaw, squash, wall, true)
                    val center = Offset(0f, wall * sqrt(1f - squash * squash) / 2f)
                    val view = framedView(w, h, 200f, 150f, k, 1f, center, yaw, squash)
                    for (x in listOf(0f, 400f)) for (y in listOf(0f, 300f)) for (z in listOf(0f, wall)) {
                        val point = view.toScreen(x, y, z)
                        assertTrue(point.x in 0f..w && point.y in 0f..h,
                            "Clipped at viewport ${w}x${h}, yaw $yaw, tilt $tilt: $point")
                    }
                }
            }
        }
    }

    @Test fun pilotDividerCannotCollapseEitherPane() {
        assertEquals(.30f, cameraPilotSplit(.5f, -900f, 400f))
        assertEquals(.70f, cameraPilotSplit(.5f, 900f, 400f))
        assertEquals(.5f, cameraPilotSplit(.5f, 100f, 0f))
    }

    @Test fun headingWrapsInBothDirections() {
        assertEquals(30f, cameraMapYaw(345f, 45f))
        assertEquals(345f, cameraMapYaw(10f, -25f))
    }
}
