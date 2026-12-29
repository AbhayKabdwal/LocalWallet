package com.localwallet.smsimport.ui.formats

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewModelScope
import com.localwallet.data.file.FileSystem
import com.localwallet.sms.SharedFormat
import com.localwallet.sms.SharedFormats
import com.localwallet.sms.SmsTemplate
import com.localwallet.sms.SmsTemplateCompiler
import com.localwallet.sms.TemplateCompileResult
import com.localwallet.smsimport.data.SmsTemplateRepository
import com.localwallet.smsimport.domain.IngestMessagesUseCase
import com.localwallet.smsimport.domain.UnrecognisedMessagesUseCase
import com.localwallet.ui.ComposeViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@Stable
@HiltViewModel
class SmsFormatsViewModel @Inject constructor(
    private val templates: SmsTemplateRepository,
    private val unrecognised: UnrecognisedMessagesUseCase,
    private val ingest: IngestMessagesUseCase,
    private val files: FileSystem,
) : ComposeViewModel<SmsFormatsState, SmsFormatsEvent>() {

    private var rows by mutableStateOf<ImmutableList<FormatRow>>(persistentListOf())
    private var unreadable by mutableIntStateOf(0)
    private var counting by mutableStateOf(true)
    private var taught = emptyList<SmsTemplate>()
    private var sharing by mutableStateOf<SmsTemplate?>(null)
    private var received by mutableStateOf<ImmutableList<SharedFormat>?>(null)

    init {
        observeTemplates()
        countUnrecognised()
    }

    @Composable
    override fun uiState(): SmsFormatsState = SmsFormatsState(
        formats = rows,
        unrecognisedCount = unreadable,
        counting = counting,
        sharing = sharing?.let { template ->
            SharingFormat(
                id = template.id,
                text = template.template,
                message = SharedFormats.write(template)
                    .takeIf { SmsTemplateCompiler.compile(template) is TemplateCompileResult.Ok },
            )
        },
        received = received?.map {
            ReceivedFormat(
                name = it.name,
                sender = it.sender,
                direction = it.direction,
                format = it.format,
                alreadyAdded = it.isAdded(),
            )
        }?.toImmutableList(),
    )

    override fun onEvent(event: SmsFormatsEvent) {
        when (event) {
            is SmsFormatsEvent.SetEnabled -> setEnabled(event.id, event.enabled)
            is SmsFormatsEvent.Delete -> delete(event.id)
            is SmsFormatsEvent.Share -> share(event.id)
            is SmsFormatsEvent.EditShared -> sharing = sharing?.copy(template = event.text)
            SmsFormatsEvent.StopSharing -> sharing = null
            is SmsFormatsEvent.Receive -> received = SharedFormats.read(event.text).toImmutableList()
            is SmsFormatsEvent.ReceiveFile -> receiveFile(event.uri)
            SmsFormatsEvent.AddReceived -> addReceived()
            SmsFormatsEvent.DiscardReceived -> received = null
            SmsFormatsEvent.Refresh -> countUnrecognised()
        }
    }

    private fun share(id: String) {
        sharing = taught.firstOrNull { it.id == id }
            ?.let { it.copy(template = SharedFormats.withoutPersonalDetails(it.template)) }
    }

    private fun receiveFile(uri: Uri) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                files.open(uri).getOrNull()?.use { stream ->
                    // A format file is tiny; don't read a video someone picked by mistake.
                    val buffer = ByteArray(MAX_FILE_BYTES)
                    var size = 0
                    while (size < buffer.size) {
                        val read = stream.read(buffer, size, buffer.size - size)
                        if (read == -1) break
                        size += read
                    }
                    String(buffer, 0, size, Charsets.UTF_8)
                }
            }
            received = SharedFormats.read(text.orEmpty()).toImmutableList()
        }
    }

    private fun addReceived() {
        val formats = received.orEmpty().filterNot { it.isAdded() }
        received = null
        viewModelScope.launch {
            formats.forEach { templates.save(it.toTemplate()) }
            ingest.retryUnread()
            countUnrecognised()
        }
    }

    private fun SharedFormat.isAdded() = taught.any {
        it.template == format && it.direction == direction && it.senderFragment == sender
    }

    private fun observeTemplates() {
        viewModelScope.launch {
            templates.templates.collectLatest { list ->
                taught = list
                rows = list.map { it.toRow() }.toImmutableList()
            }
        }
    }

    private fun countUnrecognised() {
        viewModelScope.launch {
            counting = true
            unreadable = runCatching { unrecognised.find().size }.getOrDefault(0)
            counting = false
        }
    }

    private fun setEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch {
            templates.setEnabled(id, enabled)
            if (enabled) ingest.retryUnread()
            countUnrecognised()
        }
    }

    private fun delete(id: String) {
        viewModelScope.launch {
            templates.delete(id)
            countUnrecognised()
        }
    }

    private fun SmsTemplate.toRow(): FormatRow {
        val problem = when (val compiled = SmsTemplateCompiler.compile(this)) {
            is TemplateCompileResult.Error -> compiled.message
            is TemplateCompileResult.Ok -> null
        }
        return FormatRow(
            id = id,
            label = label,
            sender = senderFragment,
            direction = direction,
            enabled = enabled,
            problem = problem,
            preview = template.replace(Regex("""\s+"""), " ").take(PREVIEW_LENGTH),
        )
    }

    companion object {
        private const val MAX_FILE_BYTES = 100_000
        private const val PREVIEW_LENGTH = 90
    }
}
