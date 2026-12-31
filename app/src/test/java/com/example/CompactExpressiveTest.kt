package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.update.UpdateCheckResult
import com.example.data.update.UpdateChecker
import com.example.domain.model.ContrastMode
import com.example.ui.theme.FixedNeutralDarkColorScheme
import com.example.ui.theme.FixedNeutralLightColorScheme
import com.example.ui.theme.applyContrastMode
import com.example.ui.theme.contrastRatio
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CompactExpressiveTest {

    @Test
    fun `fallback palettes use google-style teal and never pure black dark surfaces`() {
        val darkPrimary = FixedNeutralDarkColorScheme.primary
        val lightPrimary = FixedNeutralLightColorScheme.primary

        // Teal has balanced green and blue channels, both strongly above red
        assertTrue("dark primary green > red", darkPrimary.green > darkPrimary.red + 0.15f)
        assertTrue("dark primary blue > red", darkPrimary.blue > darkPrimary.red + 0.15f)
        assertTrue("dark primary green ~= blue (teal)", abs(darkPrimary.green - darkPrimary.blue) < 0.08f)

        assertTrue("light primary green > red", lightPrimary.green > lightPrimary.red + 0.25f)
        assertTrue("light primary blue > red", lightPrimary.blue > lightPrimary.red + 0.25f)
        assertTrue("light primary green ~= blue (teal)", abs(lightPrimary.green - lightPrimary.blue) < 0.08f)

        // Never pure black background or surface in dark mode
        assertTrue(FixedNeutralDarkColorScheme.background != Color.Black)
        assertTrue(FixedNeutralDarkColorScheme.surface != Color.Black)
    }

    @Test
    fun `fallback dark contrast schemes satisfy WCAG ratios and increase monotonically`() {
        val defaultScheme = applyContrastMode(FixedNeutralDarkColorScheme, darkTheme = true, ContrastMode.DEFAULT)
        val mediumScheme = applyContrastMode(FixedNeutralDarkColorScheme, darkTheme = true, ContrastMode.MEDIUM)
        val highScheme = applyContrastMode(FixedNeutralDarkColorScheme, darkTheme = true, ContrastMode.HIGH)

        listOf(defaultScheme, mediumScheme, highScheme).forEach { scheme ->
            assertTrue("onSurface/surface >= 4.5", contrastRatio(scheme.onSurface, scheme.surface) >= 4.5f)
            assertTrue("onSurfaceVariant/container >= 4.5", contrastRatio(scheme.onSurfaceVariant, scheme.surfaceContainer) >= 4.5f)
            assertTrue("primary/container >= 4.5", contrastRatio(scheme.primary, scheme.surfaceContainer) >= 4.5f)
            assertTrue("outline/container >= 3.0", contrastRatio(scheme.outline, scheme.surfaceContainer) >= 3.0f)
        }

        assertTrue(
            contrastRatio(mediumScheme.onSurfaceVariant, mediumScheme.surfaceContainerHigh) >=
                contrastRatio(defaultScheme.onSurfaceVariant, defaultScheme.surfaceContainerHigh)
        )
        assertTrue(
            contrastRatio(highScheme.onSurfaceVariant, highScheme.surfaceContainerHigh) >
                contrastRatio(mediumScheme.onSurfaceVariant, mediumScheme.surfaceContainerHigh)
        )
        assertTrue(
            contrastRatio(highScheme.outline, highScheme.surfaceContainer) >
                contrastRatio(mediumScheme.outline, mediumScheme.surfaceContainer)
        )
    }

    @Test
    fun `fallback light contrast schemes satisfy WCAG ratios and increase monotonically`() {
        val defaultScheme = applyContrastMode(FixedNeutralLightColorScheme, darkTheme = false, ContrastMode.DEFAULT)
        val mediumScheme = applyContrastMode(FixedNeutralLightColorScheme, darkTheme = false, ContrastMode.MEDIUM)
        val highScheme = applyContrastMode(FixedNeutralLightColorScheme, darkTheme = false, ContrastMode.HIGH)

        listOf(defaultScheme, mediumScheme, highScheme).forEach { scheme ->
            assertTrue("onSurface/surface >= 4.5", contrastRatio(scheme.onSurface, scheme.surface) >= 4.5f)
            assertTrue("onSurfaceVariant/container >= 4.5", contrastRatio(scheme.onSurfaceVariant, scheme.surfaceContainer) >= 4.5f)
            assertTrue("primary/container >= 4.5", contrastRatio(scheme.primary, scheme.surfaceContainer) >= 4.5f)
            assertTrue("outline/container >= 3.0", contrastRatio(scheme.outline, scheme.surfaceContainer) >= 3.0f)
        }

        assertTrue(
            contrastRatio(mediumScheme.onSurfaceVariant, mediumScheme.surfaceContainerHigh) >=
                contrastRatio(defaultScheme.onSurfaceVariant, defaultScheme.surfaceContainerHigh)
        )
        assertTrue(
            contrastRatio(highScheme.onSurfaceVariant, highScheme.surfaceContainerHigh) >
                contrastRatio(mediumScheme.onSurfaceVariant, mediumScheme.surfaceContainerHigh)
        )
        assertTrue(
            contrastRatio(highScheme.outline, highScheme.surfaceContainer) >
                contrastRatio(mediumScheme.outline, mediumScheme.surfaceContainer)
        )
    }

    @Test
    fun `update checker compares semver strings accurately`() {
        assertTrue(UpdateChecker.isNewerVersion(remote = "v1.0.1", current = "1.0.0"))
        assertTrue(UpdateChecker.isNewerVersion(remote = "1.2.0", current = "1.1.9"))
        assertTrue(UpdateChecker.isNewerVersion(remote = "2.0.0", current = "1.99.99"))
        assertFalse(UpdateChecker.isNewerVersion(remote = "v1.0.0", current = "1.0.0"))
        assertFalse(UpdateChecker.isNewerVersion(remote = "1.0.9", current = "1.1.0"))
        assertFalse(UpdateChecker.isNewerVersion(remote = "invalid", current = "1.0.0"))
    }

    @Test
    fun `update checker parses latest release JSON and picks first apk asset`() {
        val json = """
            {
              "tag_name": "v1.2.0",
              "assets": [
                {"name": "checksums.txt", "browser_download_url": "https://example.com/checksums.txt"},
                {"name": "trace-1.2.0.apk", "browser_download_url": "https://example.com/trace-1.2.0.apk"}
              ]
            }
        """.trimIndent()

        val newer = UpdateChecker.parseLatestRelease(json, currentVersionName = "1.1.0")
        assertTrue(newer is UpdateCheckResult.UpdateAvailable)
        val available = newer as UpdateCheckResult.UpdateAvailable
        assertEquals("1.2.0", available.version)
        assertEquals("https://example.com/trace-1.2.0.apk", available.downloadUrl)

        val same = UpdateChecker.parseLatestRelease(json, currentVersionName = "1.2.0")
        assertEquals(UpdateCheckResult.UpToDate, same)

        val badJson = """{"tag_name": "v2.0.0", "assets": []}"""
        assertEquals(UpdateCheckResult.Unavailable, UpdateChecker.parseLatestRelease(badJson, "1.0.0"))
    }
}
