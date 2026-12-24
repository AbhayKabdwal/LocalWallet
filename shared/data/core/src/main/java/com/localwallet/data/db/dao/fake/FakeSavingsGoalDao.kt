package com.localwallet.data.db.dao.fake

import com.localwallet.data.db.dao.read.SavingsGoalDao
import com.localwallet.data.db.dao.write.WriteSavingsGoalDao
import com.localwallet.data.db.entity.SavingsGoalEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import org.jetbrains.annotations.VisibleForTesting
import java.util.UUID

@VisibleForTesting
class FakeSavingsGoalDao : SavingsGoalDao, WriteSavingsGoalDao {
    private val items = MutableStateFlow(emptyMap<UUID, SavingsGoalEntity>())

    override suspend fun findAll() = findAllIncludingArchived().filter { !it.archived }

    override fun findAllFlow(): Flow<List<SavingsGoalEntity>> = items.map { goals ->
        goals.values.filter { !it.archived }.sortedBy { it.orderNum }
    }

    override suspend fun findAllIncludingArchived() = items.value.values.sortedBy { it.orderNum }

    override suspend fun findById(id: UUID) = items.value[id]

    override suspend fun findMaxOrderNum() = items.value.values.maxOfOrNull { it.orderNum }

    override suspend fun save(value: SavingsGoalEntity) = items.update { it + (value.id to value) }

    override suspend fun saveMany(value: List<SavingsGoalEntity>) =
        items.update { goals -> goals + value.associateBy { it.id } }

    override suspend fun deleteById(id: UUID) = items.update { it - id }

    override suspend fun deleteAll() = items.update { emptyMap() }
}
