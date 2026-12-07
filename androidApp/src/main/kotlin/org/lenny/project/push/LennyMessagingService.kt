package org.lenny.project.push

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.lenny.project.MainActivity
import org.lenny.project.MyApplication
import org.lenny.project.R
import org.lenny.project.navigation.appNavigation.PushChatDestination
import java.util.UUID

class LennyMessagingService : FirebaseMessagingService() {
    private val push get() = (application as MyApplication).push

    override fun onRegistered(installationId: String) {
        push.onRegistered(installationId)
    }

    @SuppressLint("MissingPermission")
    override fun onMessageReceived(message: RemoteMessage) {
        val destination = chatDestination { message.data[it] } ?: return
        if (!push.canDisplayFor(destination.accountId)) return
        val notificationId = message.data["notificationId"] ?: return
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra("type", MESSAGE_RECEIVED)
            putExtra("accountId", destination.accountId)
            putExtra("conversationId", destination.conversationId)
        }
        val tap = PendingIntent.getActivity(
            this, notificationId.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, getString(R.string.push_message_channel_id))
            .setSmallIcon(R.drawable.ic_push_message)
            .setContentTitle(getString(R.string.push_new_message_title))
            .setContentText(getString(R.string.push_new_message_body))
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setContentIntent(tap)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(this).notify(notificationId, 0, notification)
        } catch (_: SecurityException) {
            // The OS permission can change between the state check and notify().
        }
    }
}

private const val MESSAGE_RECEIVED = "MESSAGE_RECEIVED"

internal fun Intent.pushChatDestination(): PushChatDestination? = chatDestination(::getStringExtra)

private fun chatDestination(value: (String) -> String?): PushChatDestination? {
    if (value("type") != MESSAGE_RECEIVED) return null
    val account = value("accountId")?.let(::canonicalUuid) ?: return null
    val conversation = value("conversationId")?.let(::canonicalUuid) ?: return null
    return PushChatDestination(account, conversation)
}

private fun canonicalUuid(raw: String): String? = runCatching { UUID.fromString(raw).toString() }.getOrNull()
