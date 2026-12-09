package org.lenny.project.push

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.installations.FirebaseInstallations
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.lenny.project.R
import org.lenny.project.auth.core.session.SessionManager
import org.lenny.project.auth.data.remote.Service

internal class AndroidPush(
    private val application: Application,
    private val sessions: SessionManager,
    private val service: Service,
) {
    val currentUser = sessions.currentUser

    private val firebase = FirebaseApp.getApps(application).firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
    private val permissions = NotificationManagerCompat.from(application)
    private val settings = application.getSharedPreferences("android_push", Context.MODE_PRIVATE)
    private val allowed = MutableStateFlow(permissions.areNotificationsEnabled())
    private val registeredId = MutableStateFlow<String?>(null)

    init {
        if (firebase != null) {
            createMessageChannel()
            CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
                combine(currentUser.map { it?.id }.distinctUntilChanged(), allowed, registeredId, ::Registration)
                    .collectLatest(::synchronize)
            }
        }
    }

    fun refreshPermission() {
        allowed.value = permissions.areNotificationsEnabled()
    }

    fun shouldRequestPermission(): Boolean {
        if (firebase == null || permissions.areNotificationsEnabled() || settings.getBoolean("permission_requested", false)) return false
        settings.edit().putBoolean("permission_requested", true).apply()
        return true
    }

    fun onRegistered(installationId: String) {
        registeredId.value = installationId
    }

    fun canDisplayFor(accountId: String) = allowed.value && currentUser.value?.id == accountId

    private fun createMessageChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                application.getString(R.string.push_message_channel_id),
                application.getString(R.string.push_message_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                enableLights(true)
                lightColor = LENNY_BRAND_COLOR
                enableVibration(true)
            }
            permissions.createNotificationChannel(channel)
        }
    }

    private suspend fun synchronize(registration: Registration) {
        val messaging = FirebaseMessaging.getInstance()
        val accountId = registration.accountId
        val canRegister = accountId != null && registration.allowed
        try {
            if (messaging.isAutoInitEnabled != canRegister) messaging.isAutoInitEnabled = canRegister
        } catch (exception: IllegalStateException) {
            Log.w("LennyPush", "Firebase messaging is unavailable")
            return
        }
        if (accountId == null) {
            permissions.cancelAll()
            return
        }
        val projectId = firebase?.options?.projectId ?: return
        var retryDelay = 2_000L
        while (sessions.currentUser.value?.id == accountId) {
            try {
                val status = if (registration.allowed) {
                    val installationId = registration.installationId ?: run {
                        messaging.register().await()
                        FirebaseInstallations.getInstance().id.await()
                    }
                    service.registerPushDevice(accountId, installationId, projectId)
                } else {
                    service.removePushDevice()
                }
                if (status in 200..299 || status in setOf(400, 401, 403)) return
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.w("LennyPush", "Device registration temporarily unavailable")
            }
            delay(retryDelay)
            retryDelay = (retryDelay * 2).coerceAtMost(60_000)
        }
    }

    private data class Registration(val accountId: String?, val allowed: Boolean, val installationId: String?)

    private companion object {
        const val LENNY_BRAND_COLOR = 0xFF0D5C58.toInt()
    }
}
