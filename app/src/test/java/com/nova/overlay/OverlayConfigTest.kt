package com.nova.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class OverlayConfigTest {
    @Test
    fun blankGameUsesDefaultProfileKey() {
        assertEquals("default", normalizeGameProfileKey("   "))
    }

    @Test
    fun gameNameIsTrimmedAndSanitized() {
        assertEquals("Mobile_Legends", normalizeGameProfileKey(" Mobile Legends "))
        assertEquals("Game_2", normalizeGameProfileKey("Game#2"))
    }

    @Test
    fun overlayScaleDoesNotExceedMaximumDimension() {
        assertEquals(0.5f, boundedOverlayScale(1f, 2000, 1000), 0.0001f)
    }

    @Test
    fun overlayScaleHasMinimumForVerySmallRequest() {
        assertEquals(0.1f, boundedOverlayScale(0f, 400, 300), 0.0001f)
    }

    @Test
    fun veryLargeBitmapStillRespectsMaximumDimension() {
        assertEquals(0.01f, boundedOverlayScale(1f, 100_000, 50_000), 0.0001f)
    }

    @Test
    fun nonFiniteScaleFallsBackToSafeValue() {
        assertEquals(0.1f, boundedOverlayScale(Float.NaN, 400, 300), 0.0001f)
    }

    @Test
    fun draggedOverlayPositionIsClampedToScreen() {
        assertEquals(0, clampOverlayPosition(-20, 200, 1000))
        assertEquals(800, clampOverlayPosition(950, 200, 1000))
        assertEquals(0, clampOverlayPosition(20, 1200, 1000))
    }

    @Test
    fun invalidMaximumDimensionReturnsSafeMinimum() {
        assertEquals(0.1f, boundedOverlayScale(1f, 400, 300, Float.NaN), 0.0001f)
        assertEquals(0.1f, boundedOverlayScale(1f, 400, 300, -1f), 0.0001f)
    }

    @Test
    fun overlayLargerThanScreenIsPinnedToOrigin() {
        assertEquals(0, clampOverlayPosition(150, 1400, 1000))
    }


    @Test
    fun savedFractionMapsToAvailableScreenRange() {
        assertEquals(0, overlayPositionFromFraction(0f, 200, 1000))
        assertEquals(400, overlayPositionFromFraction(.5f, 200, 1000))
        assertEquals(800, overlayPositionFromFraction(1f, 200, 1000))
    }

    @Test
    fun savedFractionIsClampedAndNonFiniteValuesAreSafe() {
        assertEquals(0, overlayPositionFromFraction(-.5f, 200, 1000))
        assertEquals(800, overlayPositionFromFraction(1.5f, 200, 1000))
        assertEquals(0, overlayPositionFromFraction(Float.NaN, 200, 1000))
    }

    @Test
    fun overlayWiderThanScreenAlwaysStartsAtZero() {
        assertEquals(0, overlayPositionFromFraction(.8f, 1200, 1000))
    }


    @Test
    fun chromaKeyKeepsPixelsWithinToleranceOpaque() {
        assertEquals(255, chromaKeyAlpha(255, 60f, 65f, 25f))
    }

    @Test
    fun chromaKeySoftensAlphaAcrossEdgeRange() {
        assertEquals(127, chromaKeyAlpha(255, 75f, 65f, 20f))
    }

    @Test
    fun chromaKeyRemovesStrongGreenAndPreservesAlphaBounds() {
        assertEquals(0, chromaKeyAlpha(255, 100f, 65f, 20f))
        assertEquals(0, chromaKeyAlpha(-10, 100f, 65f, 20f))
        assertEquals(255, chromaKeyAlpha(300, 60f, 65f, 20f))
    }

    @Test
    fun chromaKeyHandlesNonFiniteSettingsWithoutCorruptingAlpha() {
        assertEquals(180, chromaKeyAlpha(180, Float.NaN, 65f, 20f))
        assertEquals(180, chromaKeyAlpha(180, 100f, Float.NaN, 20f))
    }



    @Test
    fun chromaDespillKeepsGreenWhenPixelIsUntouched() {
        assertEquals(220, chromaDespillGreen(40, 220, 30, 255, 255))
    }

    @Test
    fun chromaDespillReducesGreenFringeInProportionToTransparency() {
        assertEquals(129, chromaDespillGreen(40, 220, 30, 255, 127))
        assertEquals(40, chromaDespillGreen(40, 220, 30, 255, 0))
    }

    @Test
    fun chromaDespillClampsInvalidChannelValues() {
        assertEquals(255, chromaDespillGreen(300, 300, -5, 255, 255))
    }

    @Test
    fun supportedEkdProfilesArePreserved() {
        listOf("ORGI", "SUPER", "VIVID", "COSTUM", "SUPER EKD").forEach {
            assertEquals(it, normalizeEkdMode(it))
        }
    }

    @Test
    fun ekdControlsClampValuesToSliderRange() {
        assertEquals(0f, normalizeEkdControl(-2f, .4f), 0.0001f)
        assertEquals(1f, normalizeEkdControl(2f, .4f), 0.0001f)
        assertEquals(.35f, normalizeEkdControl(.35f, .4f), 0.0001f)
    }

    @Test
    fun ekdControlsReplaceNonFiniteSavedValuesWithDefaults() {
        assertEquals(.4f, normalizeEkdControl(Float.NaN, .4f), 0.0001f)
        assertEquals(.5f, normalizeEkdControl(Float.POSITIVE_INFINITY, .5f), 0.0001f)
    }

    @Test
    fun unknownOrMissingEkdProfileFallsBackToOriginal() {
        assertEquals("ORGI", normalizeEkdMode(null))
        assertEquals("ORGI", normalizeEkdMode(""))
        assertEquals("ORGI", normalizeEkdMode("DLSS"))
    }

    @Test
    fun originalAndVividProfilesDoNotApplySharpening() {
        assertEquals(0f, ekdSharpnessAmount("ORGI", 1f, 1f), 0.0001f)
        assertEquals(0f, ekdSharpnessAmount("VIVID", 1f, 1f), 0.0001f)
        assertEquals(0f, ekdSharpnessAmount("COSTUM", 1f, 1f), 0.0001f)
    }

    @Test
    fun superProfileUsesQualityWithinExpectedRange() {
        assertEquals(0.36f, ekdSharpnessAmount("SUPER", 0f, 0f), 0.0001f)
        assertEquals(0.60f, ekdSharpnessAmount("SUPER", 1f, 1f), 0.0001f)
    }

    @Test
    fun superEkdStrengthAndQualityAreClamped() {
        assertEquals(0.598f, ekdSharpnessAmount("SUPER EKD", -1f, 1f), 0.0001f)
        assertEquals(0.8f, ekdSharpnessAmount("SUPER EKD", 1f, 1f), 0.0001f)
        assertEquals(0.68f, ekdSharpnessAmount("SUPER EKD", 1f, 0f), 0.0001f)
    }

    @Test
    fun invalidBitmapDimensionsReturnSafeMinimum() {
        assertEquals(0.1f, boundedOverlayScale(1f, 0, 500), 0.0001f)
    }
}
