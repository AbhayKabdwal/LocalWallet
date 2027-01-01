package com.localwallet.smsimport.ui

import arrow.core.Either
import arrow.core.right
import com.localwallet.data.model.inTreeOrder
import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.localwallet.data.repository.AccountRepository
import com.localwallet.data.repository.CategoryRepository
import com.localwallet.data.repository.CategoryRuleRepository
import com.localwallet.smsimport.data.SmsImportDao
import com.localwallet.smsimport.data.SmsImportLogEntity
import com.localwallet.smsimport.data.SmsPendingEntity
import com.localwallet.smsimport.domain.AlertCurrencyUseCase
import com.localwallet.smsimport.domain.BalanceCheckUseCase
import com.localwallet.smsimport.domain.CommitSmsTransactionUseCase
import com.localwallet.smsimport.domain.DecideAlertUseCase
import com.localwallet.smsimport.domain.IngestMessagesUseCase
import com.localwallet.smsimport.notifications.BankNotificationListener
import com.localwallet.smsimport.notifications.NotificationSourceSettings
import com.localwallet.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DateFormat
import java.util.Date
import java.util.UUID
import javax.inject.Inject

@Stable
@SuppressLint("StaticFieldLeak")
@HiltViewModel
class SmsReviewViewModel @Inject constructor(
    private val dao: SmsImportDao,
    private val commit: CommitSmsTransactionUseCase,
    private val decideAlert: DecideAlertUseCase,
    private val alertCurrency: AlertCurrencyUseCase,
    private val balanceCheck: BalanceCheckUseCase,
    private val notificationSource: NotificationSourceSettings,
    @dagger.hilt.android.qualifiers.ApplicationContext
    private val appContext: android.content.Context,
    private val accountRepository: AccountRepository,
    private val categoryRepository: CategoryRepository,
    private val categoryRules: CategoryRuleRepository,
) : ComposeViewModel<SmsReviewState, SmsReviewEvent>() {

    private var loading by mutableStateOf(true)
    private var reviewed by mutableIntStateOf(0)
    private var error by mutableStateOf<String?>(null)
    private var notificationSourceOn by mutableStateOf(false)
    private var notificationAccessGranted by mutableStateOf(
        BankNotificationListener.isGranted(appContext),
    )

    private var accounts by mutableStateOf<ImmutableList<AccountOption>>(persistentListOf())
    private var categories by mutableStateOf<ImmutableList<CategoryOption>>(persistentListOf())

    private var suggestion by mutableStateOf<AlertSuggestion?>(null)

    private var drifts by mutableStateOf<ImmutableList<BalanceDrift>>(persistentListOf())
    private var adjustmentCategoryId by mutableStateOf<UUID?>(null)

    init {
        loadPickerOptions()
        loadNotificationSource()
    }

    @Composable
    override fun uiState(): SmsReviewState {
        val pending by dao.pending().collectAsState(initial = emptyList())
        val current = pending.firstOrNull()

        // Suggestions come from what the user chose last time for this card /
        // merchant, which is what makes repeat reviews fast.
        LaunchedSuggestions(current)
        // Balance checks run only once the queue is empty. Asking earlier would
        // compare the wallet against the bank while transactions the user is
        // about to accept are still missing from it, and "correct" the
        // difference they were in the middle of importing.
        LaunchedBalanceChecks(queueEmpty = current == null)

        return SmsReviewState(
            notificationSourceOn = notificationSourceOn,
            notificationAccessGranted = notificationAccessGranted,
            loading = loading,
            current = current,
            remaining = pending.size,
            reviewedThisSession = reviewed,
            accounts = accounts,
            categories = categories,
            // Never the previous alert's while this one's are still being looked up.
            suggestion = suggestion?.takeIf { it.sourceId == current?.sourceId },
            balanceDrifts = drifts,
            suggestedAdjustmentCategoryId = adjustmentCategoryId,
            error = error,
        )
    }

    @Composable
    private fun LaunchedSuggestions(current: SmsPendingEntity?) {
        androidx.compose.runtime.LaunchedEffect(current?.sourceId, accounts) {
            suggestion = current?.let {
                AlertSuggestion(
                    sourceId = it.sourceId,
                    accountId = it.accountHint
                        ?.let { hint -> dao.accountForHint(hint) }
                        ?.let(::uuidOrNull)
                        // The account may have been deleted since.
                        ?.takeIf { id -> accounts.any { account -> account.id == id } },
                    categoryId = it.merchant?.let { name -> categoryRules.categoryFor(name)?.value },
                    converted = convertedAmounts(it),
                )
            }
        }
    }

    /** The alert's amount in every other currency an account has, where a rate is known. */
    private suspend fun convertedAmounts(alert: SmsPendingEntity): ImmutableMap<String, String> {
        val from = alert.currency ?: return persistentMapOf()
        val amount = alert.amount.toBigDecimalOrNull() ?: return persistentMapOf()
        return accounts.map { it.currency }.distinct().filter { it != from }
            .mapNotNull { to -> alertCurrency.convert(amount, from, to)?.let { to to it.toPlainString() } }
            .toMap().toImmutableMap()
    }

    @Composable
    private fun LaunchedBalanceChecks(queueEmpty: Boolean) {
        androidx.compose.runtime.LaunchedEffect(queueEmpty) {
            if (queueEmpty) refreshBalanceChecks() else drifts = persistentListOf()
        }
    }

    override fun onEvent(event: SmsReviewEvent) {
        when (event) {
            is SmsReviewEvent.ApplyBalance -> applyBalance(event)
            is SmsReviewEvent.DismissBalance -> dismissBalance(event.accountHint)
            is SmsReviewEvent.Add -> add(event)
            is SmsReviewEvent.Skip -> decide(event.sourceId, SmsImportLogEntity.STATUS_SKIPPED)
            is SmsReviewEvent.NotATransaction ->
                decide(event.sourceId, SmsImportLogEntity.STATUS_NOT_A_TRANSACTION)
            is SmsReviewEvent.IgnoreSender -> settle(event.sourceId) { commit.blockSender(it).right() }
            SmsReviewEvent.AddAllHighConfidence -> addAllHighConfidence()
            SmsReviewEvent.DismissError -> error = null
            is SmsReviewEvent.SetNotificationSource -> setNotificationSource(event.enabled)
            SmsReviewEvent.RefreshNotificationAccess -> {
                notificationAccessGranted = BankNotificationListener.isGranted(appContext)
            }
        }
    }

    private fun add(event: SmsReviewEvent.Add) {
        settle(event.sourceId) { alert ->
            commit.commit(
                CommitSmsTransactionUseCase.Input(
                    pending = alert,
                    accountId = event.accountId,
                    categoryId = event.categoryId,
                    amountOverride = event.amount,
                    titleOverride = event.title,
                ),
            )
        }
    }

    private fun decide(sourceId: String, status: String) {
        settle(sourceId) { commit.dismiss(it, status).right() }
    }

    private fun settle(
        sourceId: String,
        action: suspend (SmsPendingEntity) -> Either<String, Unit>,
    ) {
        viewModelScope.launch {
            decideAlert.decide(sourceId, action)?.fold(
                ifLeft = { error = it },
                ifRight = {
                    error = null
                    reviewed++
                },
            )
        }
    }

    /**
     * Bulk accept, but only for items the parser is confident about *and* whose
     * account is already known. Anything else still needs a look.
     */
    private fun addAllHighConfidence() {
        viewModelScope.launch {
            val items = dao.pending().first()
            for (item in items) {
                if (item.confidence < IngestMessagesUseCase.HIGH_CONFIDENCE) continue
                if (item.possibleDuplicate) continue
                val accountId = item.accountHint
                    ?.let { dao.accountForHint(it) }
                    ?.let(::uuidOrNull) ?: continue
                val categoryId = item.merchant
                    ?.let { categoryRules.categoryFor(it)?.value }

                decideAlert.decide(item.sourceId) {
                    commit.commit(
                        CommitSmsTransactionUseCase.Input(
                            pending = it,
                            accountId = accountId,
                            categoryId = categoryId,
                        ),
                    )
                }?.onRight { reviewed++ }
            }
        }
    }

    private fun loadNotificationSource() {
        viewModelScope.launch {
            notificationSourceOn = notificationSource.enabled()
            loading = false
        }
    }

    private fun setNotificationSource(enabled: Boolean) {
        viewModelScope.launch {
            notificationSource.setEnabled(enabled)
            notificationSourceOn = enabled
            notificationAccessGranted = BankNotificationListener.isGranted(appContext)
        }
    }

    private fun loadPickerOptions() {
        viewModelScope.launch {
            accounts = accountRepository.findAll()
                .map { AccountOption(id = it.id.value, name = it.name.value, currency = it.asset.code) }
                .toImmutableList()
            categories = categoryRepository.findAll().inTreeOrder()
                .map { CategoryOption(id = it.id.value, name = it.name.value) }
                .toImmutableList()
            // A correction is not really spending, so it wants the catch-all
            // category if the user has one rather than a guess at a real one.
            adjustmentCategoryId = categories
                .firstOrNull { option ->
                    adjustmentCategoryNames.any { option.name.lowercase().contains(it) }
                }
                ?.id
        }
    }

    private fun refreshBalanceChecks() {
        viewModelScope.launch {
            drifts = runCatching { balanceCheck.drifts() }
                .getOrDefault(emptyList())
                .filterNot { it.dismissed }
                .map { it.toUi() }
                .toImmutableList()
        }
    }

    private fun applyBalance(event: SmsReviewEvent.ApplyBalance) {
        viewModelScope.launch {
            balanceCheck.reconcile(
                hint = event.accountHint,
                accountId = event.accountId,
                categoryId = event.categoryId,
            ).fold(
                ifLeft = { error = it },
                ifRight = { refreshBalanceChecks() },
            )
        }
    }

    private fun dismissBalance(hint: String) {
        viewModelScope.launch {
            balanceCheck.dismiss(hint)
            refreshBalanceChecks()
        }
    }

    private fun BalanceCheckUseCase.Drift.toUi() = BalanceDrift(
        accountHint = accountHint,
        accountId = accountId,
        accountName = accountName,
        bankBalance = bankBalance.toMoney(),
        appBalance = appBalance.toMoney(),
        difference = difference.abs().toMoney(),
        walletIsBehind = difference > BigDecimal.ZERO,
        currency = currency.orEmpty(),
        observed = dateFormat.format(Date(observedAtMillis)),
    )

    private fun BigDecimal.toMoney(): String =
        setScale(MONEY_SCALE, RoundingMode.HALF_UP).toPlainString()

    private fun uuidOrNull(raw: String): UUID? = runCatching { UUID.fromString(raw) }.getOrNull()

    companion object {
        private const val MONEY_SCALE = 2
        private val dateFormat: DateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM)

        /**
         * Names people give the category that means "not really a thing I
         * bought", in rough order of how clearly they mean it.
         */
        private val adjustmentCategoryNames = listOf("misc", "other", "adjust", "unknown")
    }
}
