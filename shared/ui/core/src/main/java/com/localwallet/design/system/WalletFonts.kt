package com.localwallet.design.system

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.localwallet.ui.R

/**
 * Raleway draws old-style digits unless told otherwise: they sit at different heights,
 * and its 0 looks like the letter o.
 */
const val EVEN_DIGITS = "lnum"

/** Even digits that are also equally wide, so amounts line up under each other. */
const val COLUMN_DIGITS = "lnum, tnum"

val HeadingFont = FontFamily(
    Font(R.font.raleway_regular, FontWeight.Normal),
    Font(R.font.raleway_medium, FontWeight.Medium),
    Font(R.font.raleway_semibold, FontWeight.SemiBold),
    Font(R.font.raleway_bold, FontWeight.Bold),
    Font(R.font.raleway_extrabold, FontWeight.ExtraBold),
    Font(R.font.raleway_black, FontWeight.Black),
)

val BodyFont = FontFamily(
    Font(R.font.opensans_regular, FontWeight.Normal),
    Font(R.font.opensans_regular, FontWeight.Medium),
    Font(R.font.opensans_semibold, FontWeight.SemiBold),
    Font(R.font.opensans_bold, FontWeight.Bold),
    Font(R.font.opensans_extrabold, FontWeight.ExtraBold),
)

/** The same two fonts the older screens use, for the Material3 ones. */
internal val WalletMaterialTypography = Typography().run {
    copy(
        displayLarge = displayLarge.heading(),
        displayMedium = displayMedium.heading(),
        displaySmall = displaySmall.heading(),
        headlineLarge = headlineLarge.heading(),
        headlineMedium = headlineMedium.heading(),
        headlineSmall = headlineSmall.heading(),
        titleLarge = titleLarge.heading(),
        titleMedium = titleMedium.heading(),
        titleSmall = titleSmall.heading(),
        bodyLarge = bodyLarge.body(),
        bodyMedium = bodyMedium.body(),
        bodySmall = bodySmall.body(),
        labelLarge = labelLarge.heading(),
        labelMedium = labelMedium.heading(),
        labelSmall = labelSmall.heading(),
    )
}

private fun TextStyle.heading() = copy(fontFamily = HeadingFont, fontFeatureSettings = EVEN_DIGITS)

private fun TextStyle.body() = copy(fontFamily = BodyFont, fontFeatureSettings = COLUMN_DIGITS)
