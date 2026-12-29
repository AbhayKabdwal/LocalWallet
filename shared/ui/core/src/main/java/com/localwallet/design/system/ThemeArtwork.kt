package com.localwallet.design.system

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.BiasAlignment
import com.localwallet.design.system.colors.ResolvedColors
import com.localwallet.ui.R
import kotlin.math.roundToInt

/**
 * The photo or print behind a picture theme. Sources are credited in NOTICE.md.
 *
 * The subject always sits to the right, because the balance is on the left.
 */
@Immutable
data class ThemeArtwork(
    @DrawableRes val image: Int,
    /** The point to look at, as fractions of the picture. */
    val focusX: Float,
    val focusY: Float,
    /** Width of the picture relative to the screen. */
    val width: Float,
    /** Bright pictures are dimmed on a dark page. */
    val dimInDark: Boolean = false,
)

private val artworks = mapOf(
    "black_cat" to ThemeArtwork(R.drawable.art_blackcat, focusX = 0.56f, focusY = 0.52f, width = 0.95f),
    "tabby" to ThemeArtwork(R.drawable.art_tabby, focusX = 0.5f, focusY = 0.53f, width = 0.85f, dimInDark = true),
    "night_blossom" to ThemeArtwork(R.drawable.art_blossom, focusX = 0.7f, focusY = 0.45f, width = 0.92f),
    "great_wave" to ThemeArtwork(R.drawable.art_wave, focusX = 0.45f, focusY = 0.35f, width = 1.5f, dimInDark = true),
)

/** The picture of a theme, or null for the plain ones. */
fun themeArtwork(paletteId: String): ThemeArtwork? = artworks[paletteId]

// Everything below is a fraction of the screen width, up to this width. On a
// tablet the picture keeps its phone size and stays in the corner.
private val MaxReferenceWidth = 420.dp

private const val FOCUS_X = 0.74f
private const val HEADER_FOCUS_Y = 0.35f

// A card is shorter than a screen, so the picture sits higher.
private const val CARD_FOCUS_Y = 0.15f

// The fade, measured down from the focus point.
private const val FADE_START = 0f
private const val FADE_END = 0.12f

/** The picture is gone after scrolling this far, before the list reaches it. */
private const val SCROLL_FADE = 0.3f

private val HeaderSpace = 104.dp
private val RightFade = 72.dp

private val NightDim = Color(0xFF8A8F9E)

/** The empty space a header leaves above its figures, so they never cover the picture. */
@Composable
fun themedHeaderSpace(): Dp = if (themeArtwork(LocalPaletteId.current) != null) HeaderSpace else 0.dp

/**
 * An opaque page in the theme's colour. Picture themes show their picture at the
 * top, faded into the page on the left and below so the text on it stays readable.
 *
 * Being opaque also stops the previous tab from showing through for a frame
 * while a new tab composes.
 *
 * @param listState the list on top of the page, so the picture leaves as the list scrolls.
 */
@Composable
fun Modifier.themedScreenBackground(listState: LazyListState): Modifier =
    themedBackground(HEADER_FOCUS_Y, WindowInsets.statusBars.getTop(LocalDensity.current), listState)

/** The same page, for a preview card inside a screen. */
@Composable
fun Modifier.themedPreviewBackground(): Modifier = themedBackground(CARD_FOCUS_Y)

@Composable
private fun Modifier.themedBackground(
    focusY: Float,
    topInset: Int = 0,
    listState: LazyListState? = null,
): Modifier {
    val colors = LocalResolvedColors.current
    val artwork = themeArtwork(LocalPaletteId.current)
        ?: return this.drawBehind { drawPlainPage(colors) }
    val image = ImageBitmap.imageResource(artwork.image)
    return this
        .clipToBounds()
        .drawBehind {
            drawRect(colors.surface)
            val alpha = 1f - (listState?.scrolledPx() ?: 0f) / (referenceWidth() * SCROLL_FADE)
            if (alpha > 0f) {
                drawArtwork(artwork, image, colors, focusY = topInset + referenceWidth() * focusY, alpha)
            }
        }
}

private fun DrawScope.referenceWidth(): Float = minOf(size.width, MaxReferenceWidth.toPx())

private fun LazyListState.scrolledPx(): Float =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat() else Float.MAX_VALUE

@Suppress("MagicNumber")
private fun DrawScope.drawPlainPage(colors: ResolvedColors) {
    drawRect(colors.surface)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(colors.primary.primary.copy(alpha = 0.03f), Color.Transparent),
            startY = 0f,
            endY = size.height * 0.55f,
        ),
    )
}

@Suppress("MagicNumber")
private fun DrawScope.drawArtwork(
    artwork: ThemeArtwork,
    image: ImageBitmap,
    colors: ResolvedColors,
    focusY: Float,
    alpha: Float,
) {
    val page = colors.surface
    val unit = referenceWidth()
    val focus = Offset(size.width - unit * (1 - FOCUS_X), focusY)
    // At least tall enough to reach the top edge.
    val height = maxOf(unit * artwork.width * image.height / image.width, focusY / artwork.focusY)
    val width = height * image.width / image.height
    val left = focus.x - width * artwork.focusX
    val top = focus.y - height * artwork.focusY
    drawImage(
        image = image,
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(width.roundToInt(), height.roundToInt()),
        alpha = alpha,
        colorFilter = ColorFilter.tint(NightDim, BlendMode.Modulate)
            .takeIf { artwork.dimInDark && !colors.isLight },
    )
    // Starts at the picture's own edge, so that edge never shows.
    val edge = left.coerceAtLeast(0f)
    drawRect(
        brush = Brush.horizontalGradient(
            0f to page,
            0.35f to page.copy(alpha = 0.72f),
            1f to page.copy(alpha = 0f),
            startX = edge,
            endX = maxOf(focus.x, edge + 1f),
        ),
    )
    if (size.width > unit) {
        // The content of a wide screen ends before the screen does, so this edge would show.
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(page.copy(alpha = 0f), page),
                startX = size.width - RightFade.toPx(),
                endX = size.width,
            ),
        )
    }
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(page.copy(alpha = 0f), page),
            startY = focus.y + unit * FADE_START,
            endY = focus.y + unit * FADE_END,
        ),
    )
}

/** The theme's picture cropped to the size of [modifier]. Decorative, so it has no description. */
@Suppress("MagicNumber")
@Composable
fun ThemeArtworkImage(artwork: ThemeArtwork, modifier: Modifier = Modifier) {
    Image(
        modifier = modifier,
        painter = painterResource(artwork.image),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alignment = BiasAlignment(artwork.focusX * 2 - 1, artwork.focusY * 2 - 1),
    )
}
