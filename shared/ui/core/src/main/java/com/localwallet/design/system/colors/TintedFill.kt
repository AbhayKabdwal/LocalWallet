package com.localwallet.design.system.colors

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** A coloured card: its [background], and the same hue made readable on top of it. */
@Immutable
data class TintedFill(val background: Color, val figure: Color)

private const val LIGHT_TINT = 0.55f
private const val DARK_TINT = 0.46f

private const val TEXT_CONTRAST = 4.5
private const val STEPS = 20

val ResolvedColors.incomeFill: TintedFill get() = tintedFill(income)

val ResolvedColors.expenseFill: TintedFill get() = tintedFill(expense)

private fun ResolvedColors.tintedFill(shades: ColorShades): TintedFill {
    // Mixed with white or black, not with the theme's card: green over a pink
    // card, or red over a blue one, would turn grey.
    val background = if (isLight) {
        lerp(Color.White, shades.kindaLight, LIGHT_TINT)
    } else {
        lerp(Color.Black, shades.primary, DARK_TINT)
    }
    // Mid-tone cards could go either way, so the direction comes from the theme:
    // darker figures on light cards, lighter ones on dark cards.
    val target = if (isLight) Color.Black else Color.White
    val figure = (0..STEPS).asSequence()
        .map { lerp(shades.primary, target, it / STEPS.toFloat()) }
        .first { it == target || contrastRatio(it, background) >= TEXT_CONTRAST }
    return TintedFill(background, figure)
}
