package com.thomaskioko.tvmaniac.core.theme.api

import kotlin.math.roundToInt

private const val HUE_GROUPS = 24
private const val MIN_CHROMA = 8
private const val WHITE = 255
private const val BLACK = 0

public data class PageTint(
    val background: Int,
    val surface: Int,
    val surfaceVariant: Int,
    val pill: Int,
    val onPill: Int,
)

public object PageTintPicker {
    public fun pick(pixels: IntArray, isDark: Boolean): PageTint? {
        if (pixels.isEmpty()) return null

        val weights = DoubleArray(HUE_GROUPS)
        val hueSums = DoubleArray(HUE_GROUPS)
        val saturationSums = DoubleArray(HUE_GROUPS)
        for (pixel in pixels) {
            val red = pixel shr 16 and 0xFF
            val green = pixel shr 8 and 0xFF
            val blue = pixel and 0xFF
            val max = maxOf(red, green, blue)
            val chroma = max - minOf(red, green, blue)
            if (pixel ushr 24 == 0 || chroma < MIN_CHROMA) continue
            val hue = hueOf(red = red, green = green, blue = blue, max = max, chroma = chroma)
            val group = (hue / (360 / HUE_GROUPS)).toInt()
            val weight = chroma.toDouble()
            weights[group] += weight
            hueSums[group] += weight * hue
            saturationSums[group] += weight * chroma / max
        }

        val group = weights.indices
            .filter { weights[it] > 0 }
            .maxByOrNull { weights[it] + (weights[(it + HUE_GROUPS - 1) % HUE_GROUPS] + weights[(it + 1) % HUE_GROUPS]) / 2 }
            ?: return tintOf(hue = 0.0, saturation = 0.0, isDark = isDark)

        return tintOf(hue = hueSums[group] / weights[group], saturation = saturationSums[group] / weights[group], isDark = isDark)
    }

    private fun hueOf(red: Int, green: Int, blue: Int, max: Int, chroma: Int): Double {
        val sector = when (max) {
            red -> (green - blue).toDouble() / chroma
            green -> (blue - red).toDouble() / chroma + 2
            else -> (red - green).toDouble() / chroma + 4
        }
        return (sector * 60 + 360) % 360
    }

    private fun tintOf(hue: Double, saturation: Double, isDark: Boolean): PageTint {
        return if (isDark) {
            val cappedSaturation = saturation.coerceAtMost(0.55)
            val background = colorOf(hue = hue, saturation = cappedSaturation, lightness = 0.1)
            PageTint(
                background = background,
                surface = background.mixedWith(WHITE, amount = 0.06),
                surfaceVariant = background.mixedWith(WHITE, amount = 0.1),
                pill = colorOf(hue = hue, saturation = cappedSaturation, lightness = 0.26),
                onPill = argb(red = WHITE, green = WHITE, blue = WHITE),
            )
        } else {
            val cappedSaturation = saturation.coerceAtMost(0.6)
            val background = colorOf(hue = hue, saturation = cappedSaturation, lightness = 0.9)
            PageTint(
                background = background,
                surface = background.mixedWith(WHITE, amount = 0.5),
                surfaceVariant = background.mixedWith(BLACK, amount = 0.06),
                pill = colorOf(hue = hue, saturation = cappedSaturation, lightness = 0.76),
                onPill = argb(red = BLACK, green = BLACK, blue = BLACK),
            )
        }
    }

    private fun colorOf(hue: Double, saturation: Double, lightness: Double): Int {
        val spread = saturation * minOf(lightness, 1 - lightness)
        fun channel(offset: Int): Int {
            val position = (offset + hue / 30) % 12
            val level = lightness - spread * maxOf(-1.0, minOf(position - 3, 9 - position, 1.0))
            return (level * 255).roundToInt()
        }
        return argb(red = channel(0), green = channel(8), blue = channel(4))
    }

    private fun Int.mixedWith(target: Int, amount: Double): Int {
        fun channel(shift: Int): Int {
            val value = this shr shift and 0xFF
            return value + ((target - value) * amount).roundToInt()
        }
        return argb(red = channel(16), green = channel(8), blue = channel(0))
    }

    private fun argb(red: Int, green: Int, blue: Int): Int = (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
}
