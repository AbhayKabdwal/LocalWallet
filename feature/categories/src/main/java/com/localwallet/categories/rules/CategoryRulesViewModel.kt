package com.localwallet.categories.rules

import com.localwallet.data.undo.UndoDelete
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.localwallet.data.model.Category
import com.localwallet.data.model.CategoryRule
import com.localwallet.data.model.Expense
import com.localwallet.data.model.Income
import com.localwallet.data.model.Transaction
import com.localwallet.data.model.Transfer
import com.localwallet.data.model.categoryFor
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.data.repository.CategoryRuleRepository
import com.localwallet.data.repository.TransactionRepository
import com.localwallet.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

@Immutable
data class CategoryRulesState(
    val rules: ImmutableList<RuleRow>,
    val categories: ImmutableList<Category>,
    /** Set right after saving a rule that also fits transactions without a category. */
    val pastMatches: PastMatches? = null,
)

@Immutable
data class RuleRow(val id: UUID, val text: String, val category: Category)

@Immutable
data class PastMatches(val rule: RuleRow, val count: Int)

sealed interface CategoryRulesEvent {
    data class Save(val id: UUID?, val text: String, val category: Category) : CategoryRulesEvent
    data class Delete(val id: UUID) : CategoryRulesEvent
    data class FilePast(val rule: RuleRow) : CategoryRulesEvent
    data object LeavePast : CategoryRulesEvent
}

/** Null until loaded. */
@Stable
@HiltViewModel
class CategoryRulesViewModel @Inject constructor(
    private val ruleRepository: CategoryRuleRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
    private val undoDelete: UndoDelete,
) : ComposeViewModel<CategoryRulesState?, CategoryRulesEvent>() {
    private var state by mutableStateOf<CategoryRulesState?>(null)

    @Composable
    override fun uiState(): CategoryRulesState? {
        LaunchedEffect(Unit) { load() }
        return state
    }

    override fun onEvent(event: CategoryRulesEvent) {
        viewModelScope.launch {
            when (event) {
                is CategoryRulesEvent.Save -> save(event)
                is CategoryRulesEvent.Delete -> {
                    undoDelete.track { ruleRepository.delete(event.id) }
                    load()
                }

                is CategoryRulesEvent.FilePast -> {
                    state = state?.copy(pastMatches = null)
                    withContext(Dispatchers.IO) {
                        transactionRepository.saveMany(
                            pastMatches(event.rule).map { it.withCategory(event.rule.category) }
                        )
                    }
                }

                CategoryRulesEvent.LeavePast -> state = state?.copy(pastMatches = null)
            }
        }
    }

    private suspend fun save(event: CategoryRulesEvent.Save) {
        val row = RuleRow(event.id ?: UUID.randomUUID(), event.text.trim(), event.category)
        ruleRepository.save(CategoryRule(row.id, row.text, row.category.id))
        val count = withContext(Dispatchers.IO) { pastMatches(row).size }
        load()
        if (count > 0) state = state?.copy(pastMatches = PastMatches(row, count))
    }

    /** Leaves out what a more specific rule sends to another category. */
    private suspend fun pastMatches(row: RuleRow): List<Transaction> {
        val rules = ruleRepository.findAll()
        val rule = CategoryRule(row.id, row.text, row.category.id)
        return transactionRepository.findAll().filter { trn ->
            val title = trn.title?.value
            trn !is Transfer && trn.category == null && title != null &&
                rule.matches(title) && rules.categoryFor(title) == row.category.id
        }
    }

    private fun Transaction.withCategory(category: Category): Transaction = when (this) {
        is Expense -> copy(category = category.id)
        is Income -> copy(category = category.id)
        is Transfer -> this
    }

    private suspend fun load() {
        val categories = categoryRepository.findAll()
        val byId = categories.associateBy { it.id }
        state = CategoryRulesState(
            rules = ruleRepository.findAll()
                .mapNotNull { rule -> byId[rule.category]?.let { RuleRow(rule.id, rule.text, it) } }
                .toImmutableList(),
            categories = categories.toImmutableList(),
        )
    }
}
