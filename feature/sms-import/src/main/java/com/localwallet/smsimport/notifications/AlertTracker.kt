package com.localwallet.smsimport.notifications

/** One text inside a notification. */
data class AlertText(
    val text: String,
    /** When it was sent, if the notification says so for each text. */
    val sentAtMillis: Long? = null,
)

/** A text that hasn't been handed over before, with a lasting id. */
data class NewAlert(val id: String, val text: String, val receivedAtMillis: Long)

/**
 * Tells texts that just arrived from ones a notification merely repeats.
 *
 * Apps keep one notification per sender and post it again, with every unread
 * text in it, each time another arrives. Reading it as new each time offered
 * the same payment once more with every later text.
 */
class AlertTracker {
    /** The lines without a time of their own, by the notification showing them. */
    private val shownLines = mutableMapOf<String, List<String>>()

    fun read(
        key: String,
        texts: List<AlertText>,
        stacked: Boolean,
        whenMillis: Long,
        postedAtMillis: Long,
    ): List<NewAlert> {
        // A text with its own time keeps the same id however often it is shown,
        // also after the app restarts, and two equal payments keep two ids.
        val (timed, untimed) = texts.partition { (it.sentAtMillis ?: 0L) > 0L }
        val fromTimed = timed.map {
            val sentAt = requireNotNull(it.sentAtMillis)
            NewAlert(
                id = "notif:$key:at$sentAt:${it.text.hashCode()}",
                text = it.text,
                receivedAtMillis = minOf(sentAt, postedAtMillis),
            )
        }
        val lines = untimed.map { it.text }
        val new = if (stacked) newLines(key, lines) else lines
        return fromTimed + new.mapIndexed { index, line ->
            NewAlert(
                // The key alone won't do: apps reuse it for the next alert.
                id = "notif:$key:$whenMillis:$index:${line.hashCode()}",
                text = line,
                receivedAtMillis = postedAtMillis,
            )
        }
    }

    /** The user or the app took the notification away, so the next one starts over. */
    fun forget(key: String) {
        shownLines.remove(key)
    }

    /** What [lines] has more of than last time; a line shown twice is two payments. */
    private fun newLines(key: String, lines: List<String>): List<String> {
        val seen = shownLines.put(key, lines).orEmpty().toMutableList()
        return lines.filterNot { seen.remove(it) }
    }
}
