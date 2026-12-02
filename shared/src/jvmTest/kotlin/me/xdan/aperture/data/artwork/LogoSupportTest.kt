package me.xdan.aperture.data.artwork

import me.xdan.aperture.data.remote.dto.TmdbImage
import me.xdan.aperture.data.remote.dto.selectBestTmdbLogo
import me.xdan.aperture.ui.artwork.isVeryDarkLogoPixels
import me.xdan.aperture.ui.artwork.isVeryLightLogoPixels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoSupportTest {

    @Test
    fun `selectBestTmdbLogo prefers language then png then landscape then votes`() {
        val logos = listOf(
            TmdbImage("/fr.png", iso6391 = "fr", aspectRatio = 3.0, voteAverage = 10.0, voteCount = 50),
            TmdbImage("/en-svg.svg", iso6391 = "en", aspectRatio = 3.2, voteAverage = 9.0, voteCount = 50),
            TmdbImage("/en-square.png", iso6391 = "en", aspectRatio = 1.0, voteAverage = 9.0, voteCount = 50),
            TmdbImage("/en-wide-low.png", iso6391 = "en", aspectRatio = 2.8, voteAverage = 4.0, voteCount = 10),
            TmdbImage("/en-wide-high.png", iso6391 = "en", aspectRatio = 2.8, voteAverage = 6.0, voteCount = 5),
            TmdbImage("/neutral.png", iso6391 = null, aspectRatio = 3.0, voteAverage = 9.0, voteCount = 100)
        )
        assertEquals("/en-wide-high.png", selectBestTmdbLogo(logos, "en"))
        assertEquals("/fr.png", selectBestTmdbLogo(logos, "fr"))
        assertEquals("/en-wide-high.png", selectBestTmdbLogo(logos, "de"))
    }

    @Test
    fun `selectBestTmdbLogo converts svg fallback to png and handles empty list`() {
        assertNull(selectBestTmdbLogo(emptyList(), "en"))
        val onlySvg = listOf(TmdbImage("vector.svg", iso6391 = "en", aspectRatio = 2.5))
        assertEquals("/vector.png", selectBestTmdbLogo(onlySvg, "en"))
    }

    @Test
    fun `logo contrast helpers detect pure dark and pure light while sparing colored or outlined logos`() {
        val transparent = 0x00000000
        val black = 0xFF0A0A0A.toInt()
        val white = 0xFFF8F8F8.toInt()
        val red = 0xFFD92626.toInt()

        assertTrue(isVeryDarkLogoPixels(intArrayOf(transparent, transparent, black, black)))
        assertFalse(isVeryLightLogoPixels(intArrayOf(transparent, transparent, black, black)))

        assertTrue(isVeryLightLogoPixels(intArrayOf(transparent, white, white, white)))
        assertFalse(isVeryDarkLogoPixels(intArrayOf(transparent, white, white, white)))

        // dark logo with bright outline shouldn't be flattened to solid white
        val outlined = intArrayOf(black, black, black, black, black, black, black, white)
        assertFalse(isVeryDarkLogoPixels(outlined))

        // colored logo keeps its original brand color
        assertFalse(isVeryDarkLogoPixels(intArrayOf(red, red, red)))
        assertFalse(isVeryLightLogoPixels(intArrayOf(red, red, red)))

        // All-transparent image is neither
        assertFalse(isVeryDarkLogoPixels(intArrayOf(transparent, transparent)))
        assertFalse(isVeryLightLogoPixels(intArrayOf(transparent, transparent)))
    }
}
