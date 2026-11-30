package com.kodraliu.localrock.ui.vacuum

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

    @Test fun headingWrapsInBothDirections() {
        assertEquals(30f, cameraMapYaw(345f, 45f))
        assertEquals(345f, cameraMapYaw(10f, -25f))
    }
}
