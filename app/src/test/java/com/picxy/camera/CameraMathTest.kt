package com.picxy.camera

import com.picxy.camera.util.CameraMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraMathTest {

    @Test
    fun horizonLevel_detectsLevelWithinTolerance() {
        assertEquals(0f, CameraMath.computeRollDegrees(0f, 9.81f), 0.01f)
        assertTrue(CameraMath.isLevel(0.8f))
        assertTrue(CameraMath.isLevel(-1.4f))
        assertFalse(CameraMath.isLevel(5.0f))
    }

    @Test
    fun zoomAndExposure_formatMinimalistLabels() {
        assertEquals(".5x", CameraMath.formatZoom(0.5f))
        assertEquals("1x", CameraMath.formatZoom(1.0f))
        assertEquals("2.5x", CameraMath.formatZoom(2.5f))
        assertEquals("+1.0 EV", CameraMath.formatExposureEv(3, 0.333f))
        assertEquals("-0.7 EV", CameraMath.formatExposureEv(-2, 0.333f))
    }

    @Test
    fun videoDuration_formatsTabularMinutesSeconds() {
        assertEquals("00:00", CameraMath.formatVideoDuration(0L))
        assertEquals("01:25", CameraMath.formatVideoDuration(85L))
    }
}
