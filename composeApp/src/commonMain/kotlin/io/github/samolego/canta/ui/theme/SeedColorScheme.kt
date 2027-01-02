// Adapted from lnkiai/m3e-canvas (MIT) — lib/color.ts
// Generates Material 3 light/dark tonal color schemes from a single seed color
// using CIE L*ab / L*Ch coordinates with sRGB gamut chroma clipping.

package io.github.samolego.canta.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

const val DEFAULT_EXPRESSIVE_SEED_ARGB: Int = 0xFF6750A4.toInt()

data class ExpressiveSeedPreset(
    val name: String,
    val argb: Int,
)

val EXPRESSIVE_SEED_PRESETS: List<ExpressiveSeedPreset> = listOf(
    ExpressiveSeedPreset("鸢尾紫", 0xFF6750A4.toInt()),
    ExpressiveSeedPreset("钴蓝", 0xFF0B57D0.toInt()),
    ExpressiveSeedPreset("绯红", 0xFFC0161B.toInt()),
    ExpressiveSeedPreset("森林绿", 0xFF2E6A45.toInt()),
    ExpressiveSeedPreset("青碧", 0xFF00696E.toInt()),
    ExpressiveSeedPreset("琥珀橙", 0xFF8B5000.toInt()),
    ExpressiveSeedPreset("莓果粉", 0xFF984061.toInt()),
    ExpressiveSeedPreset("烟灰紫", 0xFF4A4459.toInt()),
)

fun parseHexSeedColor(input: String): Int? {
    val cleaned = input.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val rgb = cleaned.toIntOrNull(16) ?: return null
    return (0xFF000000.toInt() or rgb)
}

fun formatHexSeedColor(argb: Int): String {
    val rgb = argb and 0xFFFFFF
    return "#" + rgb.toString(16).uppercase().padStart(6, '0')
}

private data class Lab(val l: Double, val a: Double, val b: Double)
private data class Lch(val l: Double, val c: Double, val h: Double)

private fun srgbToLinear(channel: Int): Double {
    val v = channel / 255.0
    return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
}

private fun linearToSrgb(v: Double): Double =
    if (v <= 0.0031308) 12.92 * v else 1.055 * v.pow(1.0 / 2.4) - 0.055

private const val WHITE_X = 0.95047
private const val WHITE_Y = 1.0
private const val WHITE_Z = 1.08883

private fun labF(t: Double): Double =
    if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116.0

private fun labFInv(t: Double): Double =
    if (t > 0.2069) t * t * t else (t - 16.0 / 116.0) / 7.787

private fun argbToLab(argb: Int): Lab {
    val r = srgbToLinear((argb shr 16) and 0xFF)
    val g = srgbToLinear((argb shr 8) and 0xFF)
    val b = srgbToLinear(argb and 0xFF)
    val x = (r * 0.4124 + g * 0.3576 + b * 0.1805) / WHITE_X
    val y = (r * 0.2126 + g * 0.7152 + b * 0.0722) / WHITE_Y
    val z = (r * 0.0193 + g * 0.1192 + b * 0.9505) / WHITE_Z
    val fx = labF(x)
    val fy = labF(y)
    val fz = labF(z)
    return Lab(116.0 * fy - 16.0, 500.0 * (fx - fy), 200.0 * (fy - fz))
}

private fun labToColorOrNull(lab: Lab): Color? {
    val fy = (lab.l + 16.0) / 116.0
    val fx = lab.a / 500.0 + fy
    val fz = fy - lab.b / 200.0
    val x = labFInv(fx) * WHITE_X
    val y = labFInv(fy) * WHITE_Y
    val z = labFInv(fz) * WHITE_Z
    val r = linearToSrgb(x * 3.2406 + y * -1.5372 + z * -0.4986)
    val g = linearToSrgb(x * -0.9689 + y * 1.8758 + z * 0.0415)
    val b = linearToSrgb(x * 0.0557 + y * -0.204 + z * 1.057)
    if (r < -0.002 || r > 1.002 || g < -0.002 || g > 1.002 || b < -0.002 || b > 1.002) {
        return null
    }
    val ri = (r.coerceIn(0.0, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
    val gi = (g.coerceIn(0.0, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
    val bi = (b.coerceIn(0.0, 1.0) * 255.0).roundToInt().coerceIn(0, 255)
    return Color(red = ri, green = gi, blue = bi)
}

private fun labToLch(lab: Lab): Lch {
    val c = hypot(lab.a, lab.b)
    var h = atan2(lab.b, lab.a) * 180.0 / PI
    if (h < 0.0) h += 360.0
    return Lch(lab.l, c, h)
}

private fun toneColor(l: Double, chroma: Double, hueDeg: Double): Color {
    val rad = hueDeg * PI / 180.0
    val cosH = cos(rad)
    val sinH = sin(rad)
    var c = chroma
    repeat(40) {
        val candidate = labToColorOrNull(Lab(l, c * cosH, c * sinH))
        if (candidate != null) return candidate
        c *= 0.88
    }
    return labToColorOrNull(Lab(l, 0.0, 0.0)) ?: Color(0xFF808080)
}

fun seedColorScheme(seedArgb: Int, darkTheme: Boolean): ColorScheme {
    val effectiveSeed = if (seedArgb == 0) DEFAULT_EXPRESSIVE_SEED_ARGB else seedArgb
    val seedLch = labToLch(argbToLab(effectiveSeed))
    val h = seedLch.h
    val primaryChroma = seedLch.c.coerceIn(32.0, 60.0)
    val secondaryChroma = (primaryChroma * 0.34).coerceIn(10.0, 20.0)
    val tertiaryHue = (h + 60.0) % 360.0
    val tertiaryChroma = (primaryChroma * 0.52).coerceIn(18.0, 32.0)
    val neutralChroma = (primaryChroma * 0.08).coerceIn(2.0, 5.0)
    val neutralVariantChroma = (primaryChroma * 0.14).coerceIn(4.0, 9.0)

    fun p(tone: Double): Color = toneColor(tone, primaryChroma, h)
    fun s(tone: Double): Color = toneColor(tone, secondaryChroma, h)
    fun t(tone: Double): Color = toneColor(tone, tertiaryChroma, tertiaryHue)
    fun n(tone: Double): Color = toneColor(tone, neutralChroma, h)
    fun nv(tone: Double): Color = toneColor(tone, neutralVariantChroma, h)

    return if (darkTheme) {
        darkColorScheme(
            primary = p(80.0),
            onPrimary = p(20.0),
            primaryContainer = p(30.0),
            onPrimaryContainer = p(90.0),
            inversePrimary = p(40.0),
            secondary = s(80.0),
            onSecondary = s(20.0),
            secondaryContainer = s(30.0),
            onSecondaryContainer = s(90.0),
            tertiary = t(80.0),
            onTertiary = t(20.0),
            tertiaryContainer = t(30.0),
            onTertiaryContainer = t(90.0),
            background = n(6.0),
            onBackground = n(90.0),
            surface = n(6.0),
            onSurface = n(90.0),
            surfaceVariant = nv(30.0),
            onSurfaceVariant = nv(80.0),
            surfaceContainerLowest = n(4.0),
            surfaceContainerLow = n(10.0),
            surfaceContainer = n(12.0),
            surfaceContainerHigh = n(17.0),
            surfaceContainerHighest = n(22.0),
            outline = nv(60.0),
            outlineVariant = nv(30.0),
            inverseSurface = n(90.0),
            inverseOnSurface = n(20.0),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
        )
    } else {
        lightColorScheme(
            primary = p(40.0),
            onPrimary = p(100.0),
            primaryContainer = p(90.0),
            onPrimaryContainer = p(10.0),
            inversePrimary = p(80.0),
            secondary = s(40.0),
            onSecondary = s(100.0),
            secondaryContainer = s(90.0),
            onSecondaryContainer = s(10.0),
            tertiary = t(40.0),
            onTertiary = t(100.0),
            tertiaryContainer = t(90.0),
            onTertiaryContainer = t(10.0),
            background = n(98.0),
            onBackground = n(10.0),
            surface = n(98.0),
            onSurface = n(10.0),
            surfaceVariant = nv(90.0),
            onSurfaceVariant = nv(30.0),
            surfaceContainerLowest = n(100.0),
            surfaceContainerLow = n(96.0),
            surfaceContainer = n(94.0),
            surfaceContainerHigh = n(92.0),
            surfaceContainerHighest = n(90.0),
            outline = nv(50.0),
            outlineVariant = nv(80.0),
            inverseSurface = n(20.0),
            inverseOnSurface = n(95.0),
            error = Color(0xFFB3261E),
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B),
        )
    }
}
