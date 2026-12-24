package com.localwallet.data.model.testing

import com.localwallet.data.model.AccountId
import com.localwallet.data.model.CategoryId
import com.localwallet.data.model.TransactionId
import java.util.UUID

object ModelFixtures {
    val AccountId = AccountId(UUID.randomUUID())
    val CategoryId = CategoryId(UUID.randomUUID())
    val TransactionId = TransactionId(UUID.randomUUID())
}
