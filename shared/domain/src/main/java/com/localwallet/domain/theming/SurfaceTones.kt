package com.localwallet.domain.theming

import androidx.compose.runtime.Immutable

/**
 * The quiet half of a theme: everything that isn't an accent.
 *
 * Each theme brings its own, for light and for dark, so switching themes
 * changes the page and the cards and not only the buttons.
 */
@Immutable
data class SurfaceTones(
    /** Behind everything. */
    val page: ColorHex,
    /** Cards, fields and chips: one gentle step off the page. */
    val card: ColorHex,
    /** Main text and figures. */
    val ink: ColorHex,
    /** Labels and supporting text. */
    val muted: ColorHex,
    /** Dividers and outlines. */
    val line: ColorHex,
)

@Immutable
data class ThemeTones(val light: SurfaceTones, val dark: SurfaceTones)

private fun tones(page: Long, card: Long, ink: Long, muted: Long, line: Long) = SurfaceTones(
    page = ColorHex(page),
    card = ColorHex(card),
    ink = ColorHex(ink),
    muted = ColorHex(muted),
    line = ColorHex(line),
)

/**
 * Looked up by palette id instead of being stored with the palette, so a saved
 * theme picks up its tones without any migration.
 */
internal object ThemeToneTable {

    /** Also used by palettes that have no tones of their own (custom or retired). */
    val Neutral = ThemeTones(
        light = tones(0xFFFAFAFC, 0xFFF0F0F5, 0xFF1A1A21, 0xFF62636E, 0xFFDCDCE5),
        dark = tones(0xFF131317, 0xFF1F1F25, 0xFFE8E8EE, 0xFFA0A1AD, 0xFF36363F),
    )

    // Black and dark pictures don't fade into a white page, so these two have no light side.
    private val BlackCatTones = tones(0xFF070706, 0xFF1C1A17, 0xFFF3EFE6, 0xFFABA598, 0xFF38342C)
    private val NightBlossomTones = tones(0xFF111615, 0xFF1F2725, 0xFFF2EBE3, 0xFFB0AAA2, 0xFF3B4441)

    private val byId = mapOf(
        "nord" to ThemeTones(
            light = tones(0xFFF4F6FA, 0xFFE5E9F0, 0xFF2E3440, 0xFF556074, 0xFFCDD5E2),
            dark = tones(0xFF2E3440, 0xFF3B4252, 0xFFECEFF4, 0xFFB4BED0, 0xFF4C566A),
        ),
        "gruvbox" to ThemeTones(
            light = tones(0xFFFBF1C7, 0xFFF2E5BC, 0xFF3C3836, 0xFF665C54, 0xFFD5C4A1),
            dark = tones(0xFF282828, 0xFF32302F, 0xFFEBDBB2, 0xFFAFA08B, 0xFF504945),
        ),
        "dracula" to ThemeTones(
            light = tones(0xFFF7F3FC, 0xFFEBE4F7, 0xFF282A36, 0xFF5F5C7A, 0xFFD6CBEA),
            dark = tones(0xFF282A36, 0xFF343746, 0xFFF8F8F2, 0xFFAFB5D0, 0xFF4B4F66),
        ),
        "solarized" to ThemeTones(
            light = tones(0xFFFDF6E3, 0xFFEEE8D5, 0xFF073642, 0xFF52676E, 0xFFD6CFB9),
            dark = tones(0xFF002B36, 0xFF073642, 0xFFEEE8D5, 0xFF9AA8A8, 0xFF1D4B58),
        ),
        "everforest" to ThemeTones(
            light = tones(0xFFF2F5EA, 0xFFE4EADA, 0xFF323C40, 0xFF55635B, 0xFFCBD5BF),
            dark = tones(0xFF2D353B, 0xFF39444A, 0xFFDDD1B6, 0xFFAEBAB1, 0xFF4F5A60),
        ),
        "catppuccin" to ThemeTones(
            light = tones(0xFFEFF1F5, 0xFFE3E7EE, 0xFF3C3F58, 0xFF5A5D75, 0xFFCCD0DA),
            dark = tones(0xFF1E1E2E, 0xFF2B2C3F, 0xFFCDD6F4, 0xFFA6ADC8, 0xFF45475A),
        ),
        "rose_pine" to ThemeTones(
            light = tones(0xFFFAF4ED, 0xFFF2E9E1, 0xFF3E3A58, 0xFF625E7A, 0xFFDFD5CF),
            dark = tones(0xFF191724, 0xFF26233A, 0xFFE0DEF4, 0xFFA8A4C0, 0xFF403D52),
        ),
        "tokyo_night" to ThemeTones(
            light = tones(0xFFEEF0F7, 0xFFDFE3F0, 0xFF2C3350, 0xFF525870, 0xFFC6CCDF),
            dark = tones(0xFF1A1B26, 0xFF24283B, 0xFFC0CAF5, 0xFF9AA5CE, 0xFF3B4261),
        ),
        "mono" to ThemeTones(
            light = tones(0xFFFFFFFF, 0xFFF1F1F1, 0xFF111111, 0xFF5C5C5C, 0xFFD9D9D9),
            dark = tones(0xFF0E0E0E, 0xFF1C1C1C, 0xFFF5F5F5, 0xFFA3A3A3, 0xFF333333),
        ),
        "lagoon" to ThemeTones(
            light = tones(0xFFF0F8F7, 0xFFDFEFED, 0xFF12312F, 0xFF48635F, 0xFFC0D9D5),
            dark = tones(0xFF0B1F20, 0xFF163233, 0xFFE2F2EF, 0xFF9DB8B4, 0xFF2A4C4D),
        ),
        "sunset" to ThemeTones(
            light = tones(0xFFFFF5F1, 0xFFFBE6DE, 0xFF3A1F2B, 0xFF735260, 0xFFEFCFC4),
            dark = tones(0xFF24141F, 0xFF36202E, 0xFFFBE9E4, 0xFFC9A9B0, 0xFF523546),
        ),
        "black_cat" to ThemeTones(
            light = BlackCatTones,
            dark = BlackCatTones,
        ),
        "tabby" to ThemeTones(
            light = tones(0xFFFAF7F2, 0xFFEFE8DE, 0xFF2B211A, 0xFF68584A, 0xFFDBCDBB),
            dark = tones(0xFF1B1613, 0xFF2B231E, 0xFFF3EADF, 0xFFB8A898, 0xFF463A31),
        ),
        "night_blossom" to ThemeTones(
            light = NightBlossomTones,
            dark = NightBlossomTones,
        ),
        "great_wave" to ThemeTones(
            light = tones(0xFFF6EFDF, 0xFFEAE0CA, 0xFF14263F, 0xFF4B5A6C, 0xFFD2C6AA),
            dark = tones(0xFF0E1A2B, 0xFF1B2B42, 0xFFEEE7D5, 0xFFA5B2C2, 0xFF314664),
        ),
    )

    fun forId(id: String): ThemeTones = byId[id] ?: Neutral
}

/** The page, card and text colours that go with this palette. */
val Palette.tones: ThemeTones get() = ThemeToneTable.forId(id)

/** Whether a theme has only a dark side, whatever the chosen mode. */
val Palette.alwaysDark: Boolean get() = tones.let { it.light == it.dark }
