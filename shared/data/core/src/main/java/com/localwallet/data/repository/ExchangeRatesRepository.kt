package com.localwallet.data.repository

import com.localwallet.base.threading.DispatchersProvider
import com.localwallet.data.db.dao.read.ExchangeRatesDao
import com.localwallet.data.db.dao.write.WriteExchangeRatesDao
import com.localwallet.data.model.ExchangeRate
import com.localwallet.data.model.primitive.AssetCode
import com.localwallet.data.repository.mapper.ExchangeRateMapper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ExchangeRatesRepository @Inject constructor(
    private val mapper: ExchangeRateMapper,
    private val exchangeRatesDao: ExchangeRatesDao,
    private val writeExchangeRatesDao: WriteExchangeRatesDao,
    private val dispatchers: DispatchersProvider,
) {
    fun findAll(): Flow<List<ExchangeRate>> =
        exchangeRatesDao.findAll().map { entities ->
            entities.mapNotNull {
                with(mapper) { it.toDomain().getOrNull() }
            }
        }.flowOn(dispatchers.io)

    suspend fun findAllManuallyOverridden(): List<ExchangeRate> =
        withContext(dispatchers.io) {
            exchangeRatesDao.findAllManuallyOverridden()
                .mapNotNull {
                    with(mapper) { it.toDomain().getOrNull() }
                }
        }

    suspend fun save(value: ExchangeRate) {
        withContext(dispatchers.io) {
            writeExchangeRatesDao.save(with(mapper) { value.toEntity() })
        }
    }

    suspend fun saveManyRates(values: List<ExchangeRate>) {
        withContext(dispatchers.io) {
            writeExchangeRatesDao.saveMany(
                values.map {
                    with(mapper) { it.toEntity() }
                },
            )
        }
    }

    suspend fun deleteAll() {
        withContext(dispatchers.io) {
            writeExchangeRatesDao.deleteAll()
        }
    }

    suspend fun deleteByBaseCurrencyAndCurrency(
        baseCurrency: AssetCode,
        currency: AssetCode
    ): Unit = withContext(dispatchers.io) {
        writeExchangeRatesDao.deleteByBaseCurrencyAndCurrency(
            baseCurrency = baseCurrency.code,
            currency = currency.code
        )
    }
}
