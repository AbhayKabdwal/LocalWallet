package com.localwallet.smsimport.notifications

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.annotation.Keep
import com.localwallet.sms.RawMessage
import com.localwallet.smsimport.domain.IngestMessagesUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Reads bank alerts from the notification shade.
 *
 * This avoids `READ_SMS`, which grants access to the whole message history,
 * and it catches payments that bank and UPI apps announce themselves. It sees
 * nothing that arrived before it was switched on.
 */
@Keep
@AndroidEntryPoint
class BankNotificationListener : NotificationListenerService() {

    @Inject
    lateinit var ingest: IngestMessagesUseCase

    @Inject
    lateinit var settings: NotificationSourceSettings

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val alerts = AlertTracker()

    @Suppress("TooGenericExceptionCaught")
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val messages = sbn.toRawMessages()
        if (messages.isEmpty()) return

        scope.launch {
            if (!settings.enabled()) return@launch
            try {
                ingest.ingest(messages, keepUnread = !sbn.isChat())
            } catch (e: Throwable) {
                // Catch Throwable, not Exception: a pattern the device's regex
                // engine rejects surfaces as an ExceptionInInitializerError
                // (an Error), and letting it escape here crashes the whole app
                // on every alert. One unreadable alert must never do that.
                // Never log the text itself - only that the read failed.
                Timber.e(e, "Could not read a notification")
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        alerts.forget(sbn.key)
    }

    /**
     * Flattens a notification into the same shape an SMS arrives in.
     *
     * One posted notification can carry more than one alert. The Messages app
     * bundles a conversation into a single MessagingStyle notification whose
     * visible text is a summary ("2 new messages"), with every actual message
     * tucked away in [Notification.EXTRA_MESSAGES]; reading only the summary
     * dropped every payment the moment a second one arrived. A bank app that
     * stacks alerts uses InboxStyle ([Notification.EXTRA_TEXT_LINES]) the same
     * way. So each shape is unfolded into its own message rather than collapsed
     * to one line, and a plain big-text alert stays a single message. Texts an
     * earlier version of the notification already showed are left out.
     *
     * The sender is the posting package rather than a phone number, so a
     * taught format's "sender contains" fragment can key on `bob` for
     * `com.bankofbaroda.upi` just as it keys on `BOBTXN` for an SMS header.
     */
    private fun StatusBarNotification.toRawMessages(): List<RawMessage> {
        val notification = notification ?: return emptyList()
        // A group summary only repeats the lines already carried by the
        // per-conversation notifications it stands for; reading it as well
        // would queue every alert twice.
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return emptyList()

        val extras = notification.extras ?: return emptyList()
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val sender = senderFor(packageName, title)

        return alerts.read(
            key = key,
            texts = messagesOf(extras).ifEmpty { linesOf(extras) },
            stacked = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES) != null,
            whenMillis = notification.`when`,
            postedAtMillis = postTime,
        ).mapNotNull { alert ->
            val body = listOf(title, alert.text).filter { it.isNotBlank() }.joinToString(". ")
            if (body.length < MIN_BODY_LENGTH) return@mapNotNull null
            RawMessage(
                sourceId = alert.id,
                sender = sender,
                body = body,
                receivedAtMillis = alert.receivedAtMillis,
            )
        }
    }

    /** The texts of a conversation, each with the time it was sent. */
    @Suppress("DEPRECATION")
    private fun messagesOf(extras: Bundle): List<AlertText> =
        extras.getParcelableArray(Notification.EXTRA_MESSAGES)
            ?.filterIsInstance<Bundle>()
            ?.mapNotNull { message ->
                message.getCharSequence("text")?.toString()?.trim()
                    ?.takeIf { it.isNotBlank() }
                    ?.let { AlertText(it, sentAtMillis = message.getLong("time")) }
            }
            .orEmpty()

    /** InboxStyle lines, or else the plain big-text or collapsed text of a simple alert. */
    private fun linesOf(extras: Bundle): List<AlertText> {
        val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim() }
            ?.filter { it.isNotBlank() }
            .orEmpty()
        if (lines.isNotEmpty()) return lines.map { AlertText(it) }

        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        return listOfNotNull(text?.trim()?.takeIf { it.isNotBlank() }?.let { AlertText(it) })
    }

    /**
     * What a taught format matches its sender fragment against.
     *
     * A messaging app relaying a bank SMS posts under its own package
     * (`com.google.android.apps.messaging`), which says nothing about the
     * bank - the title holds the real sender there. Everything else is keyed
     * on the package, which is the bank's own app.
     */
    private fun senderFor(packageName: String, title: String): String = when {
        packageName in relayPackages && title.isNotBlank() -> title
        else -> packageName
    }

    /** A person's message, as opposed to a text message app relaying the bank's. */
    private fun StatusBarNotification.isChat(): Boolean =
        notification?.category == Notification.CATEGORY_MESSAGE && packageName !in relayPackages

    override fun onListenerConnected() {
        super.onListenerConnected()
        Timber.d("Bank notification listener connected")
    }

    companion object {
        /** Apps that post someone else's message, so the title is the sender. */
        private val relayPackages = setOf(
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.android.messaging",
            "com.android.mms",
            "org.thoughtcrime.securesms",
        )

        /** Below this a notification is a status line, not a bank alert. */
        private const val MIN_BODY_LENGTH = 16

        /** Whether the user has granted notification access to this app. */
        fun isGranted(context: Context): Boolean {
            val enabled = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ).orEmpty()
            val component = ComponentName(context, BankNotificationListener::class.java)
            return enabled.split(":").any {
                ComponentName.unflattenFromString(it) == component
            }
        }

        /** The system screen where notification access is granted. */
        fun settingsIntent(): Intent =
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
