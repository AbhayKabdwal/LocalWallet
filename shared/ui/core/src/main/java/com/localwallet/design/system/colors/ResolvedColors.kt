package com.localwallet.design.system.colors

import com.localwallet.domain.theming.alwaysDark
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.localwallet.domain.theming.AppTheme
import com.localwallet.domain.theming.ColorHex
import com.localwallet.domain.theming.Emphasis
import com.localwallet.domain.theming.ThemeMode
import com.localwallet.domain.theming.tones

/**
 * Every colour the app draws with, derived once from an [AppTheme].
 *
 * Both colour systems in this codebase read from this one object: the Material3
 * [androidx.compose.material3.ColorScheme] and the legacy `UI.colors`. That is
 * what keeps a user's palette consistent across new and old screens.
 */
@Immutable
data class ResolvedColors(
    val isLight: Boolean,
    val emphasis: Emphasis,

    val primary: ColorShades,
    val secondary: ColorShades,
    val income: ColorShades,
    val expense: ColorShades,
    val warning: ColorShades,

    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val gray: Color,
) {
    val onPrimary: Color get() = onColorFor(primary.primary)
    val onSecondary: Color get() = onColorFor(secondary.primary)
    val onIncome: Color get() = onColorFor(income.primary)
    val onExpense: Color get() = onColorFor(expense.primary)
}

private fun ColorHex.toColor() = Color(argb.toInt())

object PaletteResolver {

    private val Black = Color(0xFF000000)

    /** Text-sized money figures use these colours, so they get the text bar. */
    private const val MONEY_CONTRAST = 4.5

    /** Icons, controls and large text. */
    private const val ACCENT_CONTRAST = 3.0

    // How far AMOLED cards and lines lift off true black, towards the theme's
    // own dark tones.
    private const val AMOLED_CARD = 0.6f
    private const val AMOLED_LINE = 0.8f

    fun resolve(theme: AppTheme, systemInDark: Boolean): ResolvedColors {
        val dark = theme.palette.alwaysDark || theme.mode.isDark(systemInDark)
        val tones = theme.palette.tones.let { if (dark) it.dark else it.light }
        val amoled = theme.mode == ThemeMode.Amoled

        val page = if (amoled) Black else tones.page.toColor()
        val card = tones.card.toColor().let { if (amoled) lerp(Black, it, AMOLED_CARD) else it }
        val line = tones.line.toColor().let { if (amoled) lerp(Black, it, AMOLED_LINE) else it }

        val p = theme.palette
        fun accent(hex: ColorHex, ratio: Double) = accent(hex.toColor(), page, card, ratio)

        return ResolvedColors(
            isLight = !dark,
            emphasis = theme.emphasis,
            primary = accent(p.primary, ACCENT_CONTRAST),
            secondary = accent(p.secondary, ACCENT_CONTRAST),
            income = accent(p.income, MONEY_CONTRAST),
            expense = accent(p.expense, MONEY_CONTRAST),
            warning = accent(p.warning, ACCENT_CONTRAST),
            surface = page,
            onSurface = tones.ink.toColor(),
            surfaceVariant = card,
            onSurfaceVariant = tones.muted.toColor(),
            outline = line,
            gray = tones.muted.toColor(),
        )
    }

    /**
     * Material You variant: chrome (primary/secondary and the surfaces) comes
     * from the wallpaper-derived [scheme], while income / expense / warning stay
     * the palette's own semantic green / red / amber - money colours must not
     * drift with the wallpaper or "spent" could end up green.
     *
     * This is what makes "Use wallpaper colours" apply across the whole app
     * (home, accounts, settings), not only the Material3-native screens: the
     * legacy `UI.colors` and `ThemeAccents` are built from this same object.
     */
    fun resolveDynamic(
        scheme: ColorScheme,
        theme: AppTheme,
        systemInDark: Boolean,
    ): ResolvedColors {
        val dark = theme.mode.isDark(systemInDark)
        val amoled = theme.mode == ThemeMode.Amoled

        val page = if (amoled) Black else scheme.surface
        val card = if (amoled) {
            lerp(Black, scheme.surfaceVariant, AMOLED_CARD)
        } else {
            scheme.surfaceVariant
        }
        val p = theme.palette
        fun accent(color: Color, ratio: Double) = accent(color, page, card, ratio)

        return ResolvedColors(
            isLight = !dark,
            emphasis = theme.emphasis,
            primary = accent(scheme.primary, ACCENT_CONTRAST),
            secondary = accent(scheme.secondary, ACCENT_CONTRAST),
            income = accent(p.income.toColor(), MONEY_CONTRAST),
            expense = accent(p.expense.toColor(), MONEY_CONTRAST),
            warning = accent(p.warning.toColor(), ACCENT_CONTRAST),
            surface = page,
            onSurface = scheme.onSurface,
            surfaceVariant = card,
            onSurfaceVariant = scheme.onSurfaceVariant,
            outline = scheme.outlineVariant,
            gray = scheme.onSurfaceVariant,
        )
    }

    private fun ThemeMode.isDark(systemInDark: Boolean) = when (this) {
        ThemeMode.Light -> false
        ThemeMode.Dark, ThemeMode.Amoled -> true
        ThemeMode.SystemAuto -> systemInDark
    }

    /**
     * Accents land on cards as often as on the bare page, and the card is the
     * harder of the two in both light and dark, so they are checked against both.
     */
    private fun accent(seed: Color, page: Color, card: Color, ratio: Double): ColorShades =
        shadesFrom(ensureContrast(ensureContrast(seed, card, ratio), page, ratio))
}
