package com.localwallet.data.model

import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.primitive.IconAsset
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.data.model.sync.Identifiable
import com.localwallet.data.model.sync.UniqueId
import java.util.UUID

@JvmInline
value class AccountId(override val value: UUID) : UniqueId

/** The days are days of the month; months that are too short use their last day. */
data class CreditCard(
    val limit: Double,
    val statementDay: Int?,
    val dueDay: Int?,
)

data class Account(
    override val id: AccountId,
    val name: NotBlankTrimmedString,
    val asset: AssetCode,
    val color: ColorInt,
    val icon: IconAsset?,
    val includeInBalance: Boolean,
    override val orderNum: Double,
    /** Null unless this is a credit card. */
    val card: CreditCard? = null,
) : Identifiable<AccountId>, Reorderable
