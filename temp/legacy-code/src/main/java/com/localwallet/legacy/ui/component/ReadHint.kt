package com.localwallet.legacy.ui.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** Names an empty text field to screen readers, which don't see a hint drawn behind it. */
fun Modifier.readHint(hint: String?, isEmpty: Boolean): Modifier =
    if (isEmpty && !hint.isNullOrBlank()) semantics { contentDescription = hint } else this
