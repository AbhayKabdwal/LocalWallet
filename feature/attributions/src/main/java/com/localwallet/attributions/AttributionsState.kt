package com.localwallet.attributions

import kotlinx.collections.immutable.ImmutableList

data class AttributionsState(
    val attributionItems: ImmutableList<AttributionItem>
)
