package com.localwallet.data.repository.mapper

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.raise.ensure
import com.localwallet.data.db.entity.AccountEntity
import com.localwallet.data.model.Account
import com.localwallet.data.model.AccountId
import com.localwallet.data.model.CreditCard
import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.model.primitive.ColorInt
import com.localwallet.data.model.primitive.IconAsset
import com.localwallet.data.model.primitive.NotBlankTrimmedString
import com.localwallet.data.repository.CurrencyRepository
import javax.inject.Inject

class AccountMapper @Inject constructor(
    private val currencyRepository: CurrencyRepository
) {
    suspend fun AccountEntity.toDomain(): Either<String, Account> = either {
        ensure(!isDeleted) { "Account is deleted" }

        Account(
            id = AccountId(id),
            name = NotBlankTrimmedString.from(name).bind(),
            asset = currency?.let(AssetCode::from)?.getOrNull()
                ?: currencyRepository.getBaseCurrency(),
            color = ColorInt(color),
            icon = icon?.let(IconAsset::from)?.getOrNull(),
            includeInBalance = includeInBalance,
            orderNum = orderNum,
            card = creditLimit?.takeIf { it > 0.0 }?.let { CreditCard(it, statementDay, dueDay) },
        )
    }

    fun Account.toEntity(): AccountEntity {
        return AccountEntity(
            name = name.value,
            currency = asset.code,
            color = color.value,
            icon = icon?.id,
            orderNum = orderNum,
            includeInBalance = includeInBalance,
            id = id.value,
            creditLimit = card?.limit,
            statementDay = card?.statementDay,
            dueDay = card?.dueDay,
            isSynced = true, // TODO: Delete this
        )
    }
}
