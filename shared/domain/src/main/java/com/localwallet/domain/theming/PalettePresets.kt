package com.localwallet.domain.theming

/**
 * The themes a user can pick from.
 *
 * Several are borrowed from well-loved open-source colour schemes. Each one is
 * designed as a set: five accents here, plus its own light and dark page, card
 * and text colours in [SurfaceTones].
 *
 * Each one has a mood of its own instead of being one more near-identical violet
 * or orange. Someone who already uses a retired theme
 * keeps it, because the palette itself is what gets saved.
 *
 * Income stays green and expense stays red in every theme. The resolver
 * contrast-checks each accent against the page and the cards.
 */
object PalettePresets {

    /** The app's own default - a friendly violet. */
    val Default = Palette.Default

    /** nordtheme.com - cool, arctic blues. */
    val Nord = Palette(
        id = "nord",
        name = "Nord",
        primary = ColorHex(0xFF5E81AC),
        secondary = ColorHex(0xFF88C0D0),
        income = ColorHex(0xFFA3BE8C),
        expense = ColorHex(0xFFBF616A),
        warning = ColorHex(0xFFEBCB8B),
    )

    /** github.com/morhetz/gruvbox - warm, retro. */
    val Gruvbox = Palette(
        id = "gruvbox",
        name = "Gruvbox",
        primary = ColorHex(0xFFFE8019),
        secondary = ColorHex(0xFF83A598),
        income = ColorHex(0xFFB8BB26),
        expense = ColorHex(0xFFFB4934),
        warning = ColorHex(0xFFFABD2F),
    )

    /** draculatheme.com - vivid neon on dark. */
    val Dracula = Palette(
        id = "dracula",
        name = "Dracula",
        primary = ColorHex(0xFFBD93F9),
        secondary = ColorHex(0xFFFF79C6),
        income = ColorHex(0xFF50FA7B),
        expense = ColorHex(0xFFFF5555),
        warning = ColorHex(0xFFFFB86C),
    )

    /** ethanschoonover.com/solarized - muted, balanced. */
    val Solarized = Palette(
        id = "solarized",
        name = "Solarized",
        primary = ColorHex(0xFF268BD2),
        secondary = ColorHex(0xFF2AA198),
        income = ColorHex(0xFF859900),
        expense = ColorHex(0xFFDC322F),
        warning = ColorHex(0xFFB58900),
    )

    /** github.com/sainnhe/everforest - soft, earthy green. */
    val Everforest = Palette(
        id = "everforest",
        name = "Everforest",
        primary = ColorHex(0xFF83C092),
        secondary = ColorHex(0xFF7FBBB3),
        income = ColorHex(0xFFA7C080),
        expense = ColorHex(0xFFE67E80),
        warning = ColorHex(0xFFDBBC7F),
    )

    /** github.com/catppuccin - soft pastels, here led by its pink. */
    val Catppuccin = Palette(
        id = "catppuccin",
        name = "Catppuccin",
        primary = ColorHex(0xFFEA76CB),
        secondary = ColorHex(0xFF179299),
        income = ColorHex(0xFF40A02B),
        expense = ColorHex(0xFFE64553),
        warning = ColorHex(0xFFDF8E1D),
    )

    /** rosepinetheme.com - dusty rose, pine and gold. */
    val RosePine = Palette(
        id = "rose_pine",
        name = "Rosé Pine",
        primary = ColorHex(0xFFD7827E),
        secondary = ColorHex(0xFF31748F),
        income = ColorHex(0xFF4E9A73),
        expense = ColorHex(0xFFD9486E),
        warning = ColorHex(0xFFEA9D34),
    )

    /** github.com/folke/tokyonight.nvim - city lights on deep blue. */
    val TokyoNight = Palette(
        id = "tokyo_night",
        name = "Tokyo Night",
        primary = ColorHex(0xFF7AA2F7),
        secondary = ColorHex(0xFF7DCFFF),
        income = ColorHex(0xFF9ECE6A),
        expense = ColorHex(0xFFF7768E),
        warning = ColorHex(0xFFE0AF68),
    )

    /** Black, white and grey. Only money has a colour. */
    val Mono = Palette(
        id = "mono",
        name = "Mono",
        primary = ColorHex(0xFF7C7C7C),
        secondary = ColorHex(0xFF9A9A9A),
        income = ColorHex(0xFF2E9E6B),
        expense = ColorHex(0xFFE5484D),
        warning = ColorHex(0xFFC98A1B),
    )

    /** Clear teal water over pale sand. */
    val Lagoon = Palette(
        id = "lagoon",
        name = "Lagoon",
        primary = ColorHex(0xFF0F9D94),
        secondary = ColorHex(0xFF4C8FD1),
        income = ColorHex(0xFF3FA35B),
        expense = ColorHex(0xFFE2574C),
        warning = ColorHex(0xFFDDA032),
    )

    /** Coral light on plum. */
    val Sunset = Palette(
        id = "sunset",
        name = "Sunset",
        primary = ColorHex(0xFFF2724B),
        secondary = ColorHex(0xFFB0578D),
        income = ColorHex(0xFF4FA673),
        expense = ColorHex(0xFFD93A52),
        warning = ColorHex(0xFFEFA63A),
    )

    /* ----- Picture themes: colours taken from a photo or a print ------------- */

    /** A black cat with one golden eye. Always dark. */
    val BlackCat = Palette(
        id = "black_cat",
        name = "Black Cat",
        primary = ColorHex(0xFFDDB23F),
        secondary = ColorHex(0xFFA89878),
        income = ColorHex(0xFF6DB38A),
        expense = ColorHex(0xFFD9655B),
        warning = ColorHex(0xFFE39B3B),
    )

    /** A tabby portrait: amber light and teal eyes. */
    val Tabby = Palette(
        id = "tabby",
        name = "Tabby",
        primary = ColorHex(0xFFB8702A),
        secondary = ColorHex(0xFF2F8A9E),
        income = ColorHex(0xFF5B9A66),
        expense = ColorHex(0xFFC04F48),
        warning = ColorHex(0xFFD99A2B),
    )

    /** Katsushika Oi's cherry blossoms at night: ink, lanterns, faded pink. Always dark. */
    val NightBlossom = Palette(
        id = "night_blossom",
        name = "Night Blossom",
        primary = ColorHex(0xFFE0A0A4),
        secondary = ColorHex(0xFFD6A060),
        income = ColorHex(0xFF7DB08C),
        expense = ColorHex(0xFFD4574A),
        warning = ColorHex(0xFFDDAE5E),
    )

    /** Hokusai's Great Wave: Prussian blue on old paper. */
    val GreatWave = Palette(
        id = "great_wave",
        name = "Great Wave",
        primary = ColorHex(0xFF2C5D94),
        secondary = ColorHex(0xFF6E9FB0),
        income = ColorHex(0xFF4E9470),
        expense = ColorHex(0xFFC0563F),
        warning = ColorHex(0xFFC99A3B),
    )

    /** Themes that were replaced. Someone who had one gets its successor. */
    internal val successors: Map<String, Palette> = mapOf(
        "neon_tokyo" to BlackCat,
        "shiba" to Tabby,
        "sakura" to NightBlossom,
        "ocean" to GreatWave,
    )

    val all: List<Palette> = listOf(
        Default,
        Nord,
        Gruvbox,
        Dracula,
        Solarized,
        Everforest,
        Catppuccin,
        RosePine,
        TokyoNight,
        Mono,
        Lagoon,
        Sunset,
        BlackCat,
        Tabby,
        NightBlossom,
        GreatWave,
    )
}
