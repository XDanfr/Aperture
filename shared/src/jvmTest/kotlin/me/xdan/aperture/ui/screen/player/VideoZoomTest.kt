package me.xdan.aperture.ui.screen.player

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VideoZoomTest {
    @Test
    fun allFiveModesMapToExpectedResizeModes() {
        assertEquals(
            listOf(
                VideoZoomMode.ORIGINAL,
                VideoZoomMode.FIT,
                VideoZoomMode.FILL,
                VideoZoomMode.MANUAL,
                VideoZoomMode.STRETCH
            ),
            VideoZoomMode.entries
        )
        assertEquals(VideoResizeModes.FIT, VideoZoomMode.ORIGINAL.media3Mode)
        assertEquals(VideoResizeModes.FIT, VideoZoomMode.FIT.media3Mode)
        assertEquals(VideoResizeModes.ZOOM, VideoZoomMode.FILL.media3Mode)
        assertEquals(VideoResizeModes.FIT, VideoZoomMode.MANUAL.media3Mode)
        assertEquals(VideoResizeModes.FILL, VideoZoomMode.STRETCH.media3Mode)
    }

    @Test
    fun nativeModesReturnNullTargetRect() {
        for (mode in listOf(VideoZoomMode.FIT, VideoZoomMode.FILL, VideoZoomMode.STRETCH)) {
            assertNull(computeVideoTargetRect(VideoZoomSettings(mode), 1920f, 1080f, 1280f, 720f))
        }
    }

    @Test
    fun zeroDimensionsReturnNullTargetRect() {
        assertNull(computeVideoTargetRect(VideoZoomSettings(VideoZoomMode.ORIGINAL), 0f, 1080f, 1280f, 720f))
        assertNull(computeVideoTargetRect(VideoZoomSettings(VideoZoomMode.ORIGINAL), 1920f, 1080f, 0f, 720f))
        assertNull(computeVideoTargetRect(VideoZoomSettings(VideoZoomMode.MANUAL), 1920f, 0f, 1920f, 1080f))
    }

    @Test
    fun originalCentersSmallerAndLargerVideos() {
        val smaller = assertNotNull(
            computeVideoTargetRect(VideoZoomSettings(VideoZoomMode.ORIGINAL), 1920f, 1080f, 1280f, 720f)
        )
        assertEquals(320f, smaller.left, 0.01f)
        assertEquals(180f, smaller.top, 0.01f)
        assertEquals(1280f, smaller.width, 0.01f)
        assertEquals(720f, smaller.height, 0.01f)

        val larger = assertNotNull(
            computeVideoTargetRect(VideoZoomSettings(VideoZoomMode.ORIGINAL), 1920f, 1080f, 3840f, 2160f)
        )
        assertEquals(-960f, larger.left, 0.01f)
        assertEquals(-540f, larger.top, 0.01f)
        assertEquals(3840f, larger.width, 0.01f)
        assertEquals(2160f, larger.height, 0.01f)
    }

    @Test
    fun manualDefaultMatchesFitForWideAndTallVideos() {
        val wide = assertNotNull(
            computeVideoTargetRect(VideoZoomSettings(VideoZoomMode.MANUAL), 1920f, 1080f, 2560f, 1080f)
        )
        assertEquals(0f, wide.left, 0.01f)
        assertEquals(1920f, wide.width, 0.01f)
        assertEquals(810f, wide.height, 0.01f)
        assertEquals(135f, wide.top, 0.01f)

        val narrow = assertNotNull(
            computeVideoTargetRect(VideoZoomSettings(VideoZoomMode.MANUAL), 1920f, 1080f, 1440f, 1080f)
        )
        assertEquals(240f, narrow.left, 0.01f)
        assertEquals(0f, narrow.top, 0.01f)
        assertEquals(1440f, narrow.width, 0.01f)
        assertEquals(1080f, narrow.height, 0.01f)
    }

    @Test
    fun manualAppliesAmountWidthAndHeightCentered() {
        val settings = VideoZoomSettings(
            mode = VideoZoomMode.MANUAL,
            manual = ManualZoomSettings(amount = 1.2f, width = 1.25f, height = 0.5f)
        )
        assertEquals(1.5f, settings.manual.scaleX, 0.001f)
        assertEquals(0.6f, settings.manual.scaleY, 0.001f)

        val rect = assertNotNull(computeVideoTargetRect(settings, 1920f, 1080f, 1920f, 1080f))
        assertEquals(2880f, rect.width, 0.1f)
        assertEquals(648f, rect.height, 0.1f)
        assertEquals(-480f, rect.left, 0.1f)
        assertEquals(216f, rect.top, 0.1f)
    }

    @Test
    fun manualZoomBeyondFitProducesOverflowRectCentered() {
        val settings = VideoZoomSettings(
            mode = VideoZoomMode.MANUAL,
            manual = ManualZoomSettings(amount = 2.0f, width = 1.0f, height = 1.0f)
        )
        val rect = assertNotNull(computeVideoTargetRect(settings, 1920f, 1080f, 1920f, 1080f))
        assertTrue(rect.width > 1920f)
        assertTrue(rect.height > 1080f)
        assertEquals(3840f, rect.width, 0.1f)
        assertEquals(2160f, rect.height, 0.1f)
        assertEquals(-960f, rect.left, 0.1f)
        assertEquals(-540f, rect.top, 0.1f)
    }

    @Test
    fun manualSnapClampsAndFormats() {
        assertEquals(0.5f, ManualZoomSettings.snap(0.1f), 0.001f)
        assertEquals(3.0f, ManualZoomSettings.snap(5.0f), 0.001f)
        assertEquals(1.25f, ManualZoomSettings.snap(1.24f), 0.001f)

        val extreme = ManualZoomSettings(amount = 3.0f, width = 3.0f, height = 0.5f)
        assertEquals(ManualZoomSettings.MAX_AXIS_SCALE, extreme.scaleX, 0.001f)
        assertEquals(1.5f, extreme.scaleY, 0.001f)

        assertTrue(ManualZoomSettings().isDefault())
        assertFalse(ManualZoomSettings(amount = 1.1f).isDefault())
        assertEquals("125% · W 100% · H 110%", ManualZoomSettings(1.25f, 1f, 1.1f).summary())
    }
}
