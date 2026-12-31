package com.localwallet.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** False in previews and screenshot tests, which have to show the end of every movement. */
@Suppress("CompositionLocalAllowlist")
val LocalMotion = staticCompositionLocalOf { true }

private const val COUNT_MS = 600
private const val FILL_MS = 500
private const val ENTER_MS = 220
private const val ENTER_ALPHA = 0.3f
private val EnterDistance = 28.dp

/** What each amount said last, so coming back to a screen doesn't count it up again. */
private val lastShown = mutableMapOf<String, Double>()

/**
 * [value], counting up or down from what was shown under [key] before. All motion here
 * stops when animations are turned off in Android.
 */
@Composable
fun countedTo(key: String, value: Double): Double {
    if (!LocalMotion.current) return value
    val from = remember(key, value) { lastShown[key] ?: 0.0 }
    val progress = remember(key, value) { Animatable(if (from == value) 1f else 0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(COUNT_MS, easing = FastOutSlowInEasing))
        lastShown[key] = value
    }
    return if (progress.value >= 1f) value else from + (value - from) * progress.value
}

/** Goes from 0 to [target] when it first appears, and from there to each new target. */
@Composable
fun filledTo(target: Float): Float {
    if (!LocalMotion.current) return target
    val fill = remember { Animatable(0f) }
    LaunchedEffect(target) { fill.animateTo(target, tween(FILL_MS, easing = FastOutSlowInEasing)) }
    return fill.value
}

/**
 * Lets what is drawn for a new [key] slide in: from the right when going deeper, from the left
 * when going back. What was there before is gone at once, so two screens never run together.
 */
@Composable
fun Modifier.slideIn(key: Any?, fromLeft: Boolean): Modifier {
    if (!LocalMotion.current) return this
    val seen = remember { mutableListOf<Any?>(null) }
    val progress = remember(key) {
        // Opening the app has its own animation.
        val first = seen[0] == null
        seen[0] = key
        Animatable(if (first) 1f else 0f)
    }
    LaunchedEffect(progress) { progress.animateTo(1f, tween(ENTER_MS, easing = FastOutSlowInEasing)) }
    return graphicsLayer {
        val left = 1f - progress.value
        alpha = 1f - left * (1f - ENTER_ALPHA)
        translationX = left * EnterDistance.toPx() * if (fromLeft) -1 else 1
    }
}
