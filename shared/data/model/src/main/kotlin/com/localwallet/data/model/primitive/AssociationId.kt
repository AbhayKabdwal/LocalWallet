package com.localwallet.data.model.primitive

import com.localwallet.data.model.sync.UniqueId
import java.util.UUID

@JvmInline
value class AssociationId(override val value: UUID) : UniqueId