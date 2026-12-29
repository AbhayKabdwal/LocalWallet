package com.localwallet.sms

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * A bank format as people pass it to each other, and as `bank-formats.json`
 * lists it.
 */
@Serializable
@Suppress("DataClassDefaultValues")
data class SharedFormat(
    @SerialName("name")
    val name: String,
    @SerialName("sender")
    val sender: String? = null,
    @SerialName("direction")
    val direction: String,
    @SerialName("currency")
    val currency: String? = null,
    @SerialName("format")
    val format: String,
    /** A made-up message this format reads. Only `bank-formats.json` needs it. */
    @SerialName("example")
    val example: String? = null,
    /** The amount in [example]. */
    @SerialName("amount")
    val amount: String? = null,
) {
    fun toTemplate(id: String = "") = SmsTemplate(
        id = id,
        label = name,
        senderFragment = sender,
        template = format,
        direction = direction,
        currency = currency,
    )
}

@Serializable
@Suppress("DataClassDefaultValues")
internal data class SharedFormatFile(
    @SerialName("localwalletFormats")
    val version: Int,
    @SerialName("formats")
    val formats: List<SharedFormat> = emptyList(),
)

/** Writes and reads formats that travel between people. Nothing here trusts what it reads. */
object SharedFormats {
    private const val VERSION = 1
    private const val MAX_TEXT = 100_000
    private const val MAX_FORMATS = 50
    private const val MAX_FORMAT_LENGTH = 1_000
    private const val MAX_NAME_LENGTH = 60

    /** Every marker is a place the matcher can backtrack, so a stranger's format gets a limited number. */
    private const val MAX_MARKERS = 12

    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        prettyPrint = true
    }

    private val greeting = Regex("""\b(dear|hi|hello)\s+[^,:.\n{]{1,40}([,:])""", RegexOption.IGNORE_CASE)
    private val address = Regex("""[A-Za-z0-9][A-Za-z0-9.\-_]*@[A-Za-z][A-Za-z0-9\-]*(?:\.[A-Za-z0-9\-]+)*""")
    private val digit = Regex("""\d""")

    /**
     * Takes out what is likely to be about the person rather than the bank.
     *
     * Digits can go without changing what the format matches, because it already
     * accepts any number there. Names elsewhere in the text can't be told from
     * the bank's wording, so the user still has to look.
     */
    fun withoutPersonalDetails(template: String): String =
        SmsTemplateCompiler.mapLiterals(template) { literal ->
            literal
                .replace(address, "{any}")
                .replace(greeting) { "${it.groupValues[1]} {any}${it.groupValues[2]}" }
                .replace(digit, "0")
        }

    fun write(template: SmsTemplate): String = json.encodeToString(
        SharedFormatFile.serializer(),
        SharedFormatFile(
            version = VERSION,
            formats = listOf(
                SharedFormat(
                    name = template.label,
                    sender = template.senderFragment,
                    direction = template.direction,
                    currency = template.currency,
                    format = template.template,
                ),
            ),
        ),
    )

    /** The usable formats in [text], which may have a message around them. Empty when there are none. */
    fun read(text: String): List<SharedFormat> {
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        if (start !in 0..<end || text.length > MAX_TEXT) return emptyList()
        return try {
            json.decodeFromString(SharedFormatFile.serializer(), text.substring(start, end + 1))
                .formats
                .take(MAX_FORMATS)
                .filter(::isUsable)
        } catch (_: SerializationException) {
            emptyList()
        }
    }

    internal fun isUsable(format: SharedFormat): Boolean =
        format.name.length in 1..MAX_NAME_LENGTH &&
            format.format.length <= MAX_FORMAT_LENGTH &&
            format.direction in setOf(SmsTemplate.DIRECTION_EXPENSE, SmsTemplate.DIRECTION_INCOME) &&
            SmsTemplateCompiler.countTokens(format.format) <= MAX_MARKERS &&
            SmsTemplateCompiler.compile(format.toTemplate()) is TemplateCompileResult.Ok
}

/**
 * Banks people contributed as plain data, in `bank-formats.json`.
 *
 * They go before the general rules because each names its bank and its exact
 * wording. Unlike a format the user taught, they still pass every filter.
 */
object CommunityFormats {
    private const val FILE = "bank-formats.json"
    private const val CONFIDENCE = 0.95

    internal val formats: List<SharedFormat> by lazy {
        CommunityFormats::class.java.classLoader
            ?.getResourceAsStream(FILE)
            ?.use { SharedFormats.read(it.readBytes().toString(Charsets.UTF_8)) }
            .orEmpty()
    }

    val rules: List<SmsRule> by lazy {
        formats.mapIndexedNotNull { index, format ->
            // Without a sender, one bank's format would read another's messages.
            if (format.sender.isNullOrBlank()) return@mapIndexedNotNull null
            when (val compiled = SmsTemplateCompiler.compile(format.toTemplate())) {
                is TemplateCompileResult.Ok -> compiled.rule.copy(
                    id = "community.$index",
                    confidence = CONFIDENCE,
                )
                is TemplateCompileResult.Error -> null
            }
        }
    }
}
