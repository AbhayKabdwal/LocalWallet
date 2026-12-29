package com.localwallet.smsimport.ui.formats

import dagger.hilt.android.qualifiers.ApplicationContext
import com.localwallet.ui.R
import android.content.Context
import android.annotation.SuppressLint
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.localwallet.sms.ParseResult
import com.localwallet.sms.RawMessage
import com.localwallet.sms.RejectReason
import com.localwallet.sms.SmsRuleSet
import com.localwallet.sms.SmsTemplate
import com.localwallet.sms.SmsTemplateCompiler
import com.localwallet.sms.SmsTemplateSuggester
import com.localwallet.sms.TemplateCompileResult
import com.localwallet.sms.TemplateProblem
import com.localwallet.sms.TransactionSmsParser
import com.localwallet.sms.TxnDirection
import com.localwallet.smsimport.data.SmsTemplateRepository
import com.localwallet.smsimport.domain.IngestMessagesUseCase
import com.localwallet.smsimport.domain.UnrecognisedMessagesUseCase
import com.localwallet.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date
import javax.inject.Inject

@SuppressLint("StaticFieldLeak")
@Stable
@HiltViewModel
class TeachFormatViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val templates: SmsTemplateRepository,
    private val unrecognised: UnrecognisedMessagesUseCase,
    private val ingest: IngestMessagesUseCase,
) : ComposeViewModel<TeachFormatState, TeachFormatEvent>() {

    private var loading by mutableStateOf(true)
    private var editing by mutableStateOf(false)
    private var candidates by mutableStateOf<ImmutableList<MessageCandidate>>(persistentListOf())

    private var templateId by mutableStateOf("")
    private var createdAt = 0L
    private var label by mutableStateOf("")
    private var senderFragment by mutableStateOf("")
    private var direction by mutableStateOf(SmsTemplate.DIRECTION_EXPENSE)
    private var template by mutableStateOf("")
    private var example by mutableStateOf("")
    private var currency by mutableStateOf<String?>(null)

    /**
     * The sender of the example, kept so the preview is honest: a format is
     * only matched against a sender that contains its fragment, and previewing
     * against a made-up sender would pass where the real one fails.
     */
    private var exampleSender by mutableStateOf("")

    private var saved by mutableStateOf(false)
    private var error by mutableStateOf<String?>(null)

    private var started = false

    @Composable
    override fun uiState(): TeachFormatState = TeachFormatState(
        loading = loading,
        editing = editing,
        candidates = candidates,
        label = label,
        senderFragment = senderFragment,
        direction = direction,
        template = template,
        example = example,
        preview = preview(),
        saveable = template.isNotBlank() && preview() is FormatPreview.Reads,
        saved = saved,
        error = error,
    )

    override fun onEvent(event: TeachFormatEvent) {
        when (event) {
            is TeachFormatEvent.Start -> start(event.templateId)
            TeachFormatEvent.Refresh -> loadCandidates()
            is TeachFormatEvent.Pick -> pick(event.sourceId)
            is TeachFormatEvent.SuggestFrom -> suggestFrom(event.body)
            TeachFormatEvent.WriteItMyself -> startBlank()
            TeachFormatEvent.BackToMessages -> editing = false
            is TeachFormatEvent.LabelChanged -> label = event.value
            is TeachFormatEvent.SenderChanged -> senderFragment = event.value
            is TeachFormatEvent.TemplateChanged -> template = event.value
            is TeachFormatEvent.ExampleChanged -> example = event.value
            is TeachFormatEvent.DirectionChanged -> direction = event.value
            is TeachFormatEvent.InsertToken -> template = "$template{${event.token}}"
            TeachFormatEvent.Save -> save()
            TeachFormatEvent.DismissError -> error = null
        }
    }

    /**
     * The screen reports which format it was opened for.
     *
     * Navigation here hands screens their arguments as objects rather than
     * through a saved-state bundle, so the id arrives as an event instead of
     * being read in the constructor.
     */
    private fun start(id: String?) {
        if (started) return
        started = true
        if (id.isNullOrBlank()) loadCandidates() else loadExisting(id)
    }

    private fun loadCandidates() {
        viewModelScope.launch {
            loading = true
            candidates = runCatching {
                unrecognised.find().map { candidate ->
                    MessageCandidate(
                        sourceId = candidate.sourceId,
                        sender = candidate.sender,
                        body = candidate.body,
                        received = dateFormat.format(Date(candidate.receivedAtMillis)),
                    )
                }
            }.getOrDefault(emptyList()).toImmutableList()
            loading = false
        }
    }

    private fun loadExisting(id: String) {
        viewModelScope.launch {
            loading = true
            templates.find(id)?.let { existing ->
                templateId = existing.id
                createdAt = existing.createdAtMillis
                label = existing.label
                senderFragment = existing.senderFragment.orEmpty()
                direction = existing.direction
                template = existing.template
                currency = existing.currency
                editing = true
            }
            loading = false
        }
    }

    /**
     * Turns the picked message into a draft template.
     *
     * The suggestion is the point of this step: the user came here because
     * their bank's messages are being ignored, not to learn a markup language.
     */
    private fun pick(sourceId: String) {
        val candidate = candidates.firstOrNull { it.sourceId == sourceId } ?: return
        val suggestion = SmsTemplateSuggester.suggest(
            RawMessage(
                sourceId = candidate.sourceId,
                sender = candidate.sender,
                body = candidate.body,
                receivedAtMillis = System.currentTimeMillis(),
            ),
        )
        templateId = ""
        createdAt = 0L
        label = suggestion.label
        senderFragment = suggestion.senderFragment.orEmpty()
        direction = suggestion.direction
        template = suggestion.template
        currency = suggestion.currency
        example = candidate.body
        exampleSender = candidate.sender
        editing = true
    }

    /**
     * Same as picking a listed alert, but for a message the user pasted in.
     *
     * The pasted text carries no sender, so the suggestion leaves the sender
     * fragment empty - the format then matches on wording alone, which is what
     * a normal user wants: they pasted the one message they have, not a header.
     */
    private fun suggestFrom(body: String) {
        val trimmed = body.trim()
        if (trimmed.isBlank()) return
        val suggestion = SmsTemplateSuggester.suggest(
            RawMessage(
                sourceId = "pasted",
                sender = "",
                body = trimmed,
                receivedAtMillis = System.currentTimeMillis(),
            ),
        )
        templateId = ""
        createdAt = 0L
        label = suggestion.label
        senderFragment = suggestion.senderFragment.orEmpty()
        direction = suggestion.direction
        template = suggestion.template
        currency = suggestion.currency
        example = trimmed
        exampleSender = ""
        editing = true
    }

    private fun startBlank() {
        templateId = ""
        createdAt = 0L
        label = ""
        senderFragment = ""
        direction = SmsTemplate.DIRECTION_EXPENSE
        template = ""
        example = ""
        exampleSender = ""
        currency = null
        editing = true
    }

    private fun draft() = SmsTemplate(
        id = templateId.ifBlank { "draft" },
        label = label.ifBlank { context.getString(R.string.format_default_name) },
        senderFragment = senderFragment.trim().takeIf { it.isNotBlank() },
        template = template,
        direction = direction,
        currency = currency,
        enabled = true,
        createdAtMillis = createdAt,
    )

    /**
     * Compiles the draft and runs it against the example, with the shipped
     * rules taken out of the way so the result can only come from the format
     * being written - otherwise a built-in rule matching the example would
     * report success for a template that does nothing.
     */
    @Suppress("ReturnCount")
    private fun preview(): FormatPreview {
        if (template.isBlank()) return FormatPreview.NeedsExample
        val compiled = when (val result = SmsTemplateCompiler.compile(draft())) {
            is TemplateCompileResult.Error -> return FormatPreview.Problem(result.problem.explain())
            is TemplateCompileResult.Ok -> result.rule
        }
        if (example.isBlank()) return FormatPreview.NeedsExample

        val parser = TransactionSmsParser(
            ruleSet = SmsRuleSet(version = 0, rules = emptyList()),
            userRules = listOf(compiled),
        )
        val sender = exampleSender.ifBlank { senderFragment }
        val result = parser.parse(
            RawMessage(
                sourceId = "preview",
                sender = sender,
                body = example,
                receivedAtMillis = System.currentTimeMillis(),
            ),
        )
        return when (result) {
            is ParseResult.Matched -> FormatPreview.Reads(
                amount = result.transaction.amount.toPlainString(),
                direction = if (result.transaction.direction == TxnDirection.Income) {
                    context.getString(R.string.money_in)
                } else {
                    context.getString(R.string.money_out)
                },
                account = result.transaction.accountHint,
                balance = result.transaction.balance?.toPlainString(),
                payee = result.transaction.merchant,
                reference = result.transaction.reference,
            )

            is ParseResult.Rejected -> FormatPreview.Problem(result.reason.explain())
        }
    }

    private fun TemplateProblem.explain(): String = context.getString(
        when (this) {
            TemplateProblem.Empty -> R.string.format_problem_empty
            TemplateProblem.AmountNotMarked -> R.string.format_problem_amount
            TemplateProblem.TooGeneral -> R.string.format_problem_general
            TemplateProblem.Unreadable -> R.string.format_problem_unreadable
        },
    )

    private fun RejectReason.explain(): String = when (this) {
        RejectReason.LooksLikeOtp ->
            context.getString(R.string.reject_otp)

        RejectReason.FailedOrReversed ->
            context.getString(R.string.reject_failed)

        RejectReason.PaymentRequest ->
            context.getString(R.string.reject_request)

        RejectReason.FutureOrScheduled ->
            context.getString(R.string.reject_future)

        RejectReason.NotFromKnownSender ->
            context.getString(R.string.reject_sender)

        else -> context.getString(R.string.reject_no_match)
    }

    private fun save() {
        viewModelScope.launch {
            val stored = runCatching { templates.save(draft().copy(id = templateId)) }
                .getOrElse {
                    error = context.getString(R.string.format_save_failed)
                    return@launch
                }
            templateId = stored.id
            runCatching { ingest.retryUnread() }
            saved = true
        }
    }

    companion object {
        private val dateFormat: DateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM)
    }
}
