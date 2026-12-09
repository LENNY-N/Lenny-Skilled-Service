package org.lenny.project.push

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.BitmapFactory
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
        val channelId = getString(R.string.push_message_channel_id)
        val defaultTitle = getString(R.string.push_new_message_title)
        val defaultBody = getString(R.string.push_new_message_body)
        val title = firstNonBlank(message.data["senderName"], message.data["title"], message.notification?.title) ?: defaultTitle
        val body = firstNonBlank(message.data["body"], message.data["message"], message.data["preview"], message.notification?.body) ?: defaultBody
        val largeIcon = BitmapFactory.decodeResource(resources, R.mipmap.ic_launcher)

        val publicNotification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_push_message)
            .setColor(LENNY_BRAND_COLOR)
            .setContentTitle(defaultTitle)
            .setContentText(defaultBody)
            .build()

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_push_message)
            .setColor(LENNY_BRAND_COLOR)
            .setLargeIcon(largeIcon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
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
private const val LENNY_BRAND_COLOR = 0xFF0D5C58.toInt()

private fun firstNonBlank(vararg candidates: String?): String? =
    candidates.firstOrNull { !it.isNullOrBlank() }?.trim()

internal fun Intent.pushChatDestination(): PushChatDestination? = chatDestination(::getStringExtra)

private fun chatDestination(value: (String) -> String?): PushChatDestination? {
    if (value("type") != MESSAGE_RECEIVED) return null
    val account = value("accountId")?.let(::canonicalUuid) ?: return null
    val conversation = value("conversationId")?.let(::canonicalUuid) ?: return null
    return PushChatDestination(account, conversation)
}

private fun canonicalUuid(raw: String): String? = runCatching { UUID.fromString(raw).toString() }.getOrNull()
