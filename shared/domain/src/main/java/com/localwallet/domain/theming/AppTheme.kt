package com.localwallet.domain.theming

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/**
 * An ARGB color stored as a Long so the serialized palette stays human-readable
 * and easy to share as text.
 */
@JvmInline
@Serializable
value class ColorHex(val argb: Long) {
    companion object {
        fun of(argb: Long) = ColorHex(argb)
    }
}

@Serializable
enum class ThemeMode {
    Light,
    Dark,
    Amoled,
    SystemAuto,
}

/**
 * How much visual "lift" the UI uses: coloured glows, gradients and elevation.
 *
 * Accent hues are identical across all three levels - only the intensity of the
 * decoration changes.
 */
@Serializable
enum class Emphasis {
    /** No coloured shadows, flat fills. */
    Flat,

    /** Noticeably softened glow and a compressed gradient ramp. */
    Subtle,

    /** The original LocalWallet look. */
    Vivid,
}

/**
 * The user-editable colour set. Every colour in the app is derived from these
 * few seeds, so a palette stays small enough to share as a short code.
 */
@Serializable
@Immutable
data class Palette(
    val id: String,
    val name: String,
    val primary: ColorHex,
    val secondary: ColorHex,
    val income: ColorHex,
    val expense: ColorHex,
    val warning: ColorHex,
) {
    companion object {
        /**
         * The default accents. Nudged a touch brighter and warmer than the old
         * set so the default theme reads friendly rather than muted: a warmer
         * violet primary, a fresher green income, and a softer coral expense
         * (still unmistakably green-for-income / red-for-expense).
         */
        val Default = Palette(
            id = "default",
            name = "Default",
            primary = ColorHex(0xFF7857FF),
            secondary = ColorHex(0xFF2BC4B2),
            income = ColorHex(0xFF1FBF8C),
            expense = ColorHex(0xFFFF5C66),
            warning = ColorHex(0xFFF7A92E),
        )
    }
}

@Serializable
@Immutable
data class AppTheme(
    val mode: ThemeMode = ThemeMode.SystemAuto,
    val palette: Palette = Palette.Default,
    val useWallpaperColors: Boolean = false,
    val emphasis: Emphasis = Emphasis.Subtle,
) {
    companion object {
        val Default = AppTheme()
    }
}
