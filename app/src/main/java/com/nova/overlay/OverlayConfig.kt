package com.nova.overlay

/** Creates a stable preferences key for a selected game name. */
internal fun normalizeGameProfileKey(gameName: String): String =
    gameName.trim().ifBlank { "default" }.replace(Regex("[^A-Za-z0-9]"), "_")

/** Keeps overlay dimensions within a practical maximum while avoiding zero-sized views. */
internal fun boundedOverlayScale(requested: Float, bitmapWidth: Int, bitmapHeight: Int, maxDimension: Float = 1000f): Float {
    if (bitmapWidth <= 0 || bitmapHeight <= 0 || !maxDimension.isFinite() || maxDimension <= 0f) return 0.1f
    val upperBound = minOf(maxDimension / bitmapWidth, maxDimension / bitmapHeight)
    val safeRequest = requested.takeIf { it.isFinite() } ?: 0.1f
    // Apply the minimum first, then the image-size ceiling so very large images remain capped.
    return safeRequest.coerceAtLeast(0.1f).coerceAtMost(upperBound)
}

/** Keeps a dragged overlay fully inside the available screen bounds. */
internal fun clampOverlayPosition(position: Int, overlaySize: Int, screenSize: Int): Int {
    val maximum = (screenSize - overlaySize).coerceAtLeast(0)
    return position.coerceIn(0, maximum)
}

/** Converts a saved 0..1 position into a safe pixel coordinate. */
internal fun overlayPositionFromFraction(fraction: Float, overlaySize: Int, screenSize: Int): Int {
    val maximum = (screenSize - overlaySize).coerceAtLeast(0)
    val safeFraction = fraction.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
    return (safeFraction * maximum).toInt().coerceIn(0, maximum)
}

/** Computes the remaining alpha for a green-screen pixel. */
internal fun chromaKeyAlpha(originalAlpha: Int, greenExcess: Float, tolerance: Float, softness: Float): Int {
    val safeAlpha = originalAlpha.coerceIn(0, 255)
    if (!greenExcess.isFinite() || !tolerance.isFinite() || !softness.isFinite()) return safeAlpha
    if (greenExcess <= tolerance) return safeAlpha
    val edge = maxOf(1f, softness)
    val fade = ((greenExcess - tolerance) / edge).coerceIn(0f, 1f)
    return (safeAlpha * (1f - fade)).toInt().coerceIn(0, 255)
}

/** Rejects unknown saved EKD profiles instead of applying an undefined visual mode. */
/** Sanitizes a saved EKD slider value before it reaches Compose controls or rendering. */
internal fun normalizeEkdControl(value: Float, fallback: Float): Float =
    (if (value.isFinite()) value else fallback).coerceIn(0f, 1f)

internal fun normalizeEkdMode(mode: String?): String = when (mode) {
    "ORGI", "SUPER", "VIVID", "COSTUM", "SUPER EKD" -> mode
    else -> "ORGI"
}

/** Reduces green spill on partially keyed pixels to soften bright green fringes. */
internal fun chromaDespillGreen(red: Int, green: Int, blue: Int, originalAlpha: Int, remainingAlpha: Int): Int {
    val safeGreen = green.coerceIn(0, 255)
    val safeOriginal = originalAlpha.coerceIn(0, 255)
    if (safeOriginal == 0) return safeGreen
    val safeRemaining = remainingAlpha.coerceIn(0, safeOriginal)
    val neutralGreen = maxOf(red.coerceIn(0, 255), blue.coerceIn(0, 255))
    val removedFraction = (safeOriginal - safeRemaining).toFloat() / safeOriginal
    return (safeGreen - (safeGreen - neutralGreen).coerceAtLeast(0) * removedFraction)
        .toInt().coerceIn(0, 255)
}

/** Hides the developer-only graphics profile from the public edition. */
internal fun availableEkdMode(mode: String, isDeveloperBuild: Boolean): String =
    if (mode == "SUPER EKD" && !isDeveloperBuild) "ORGI" else normalizeEkdMode(mode)
