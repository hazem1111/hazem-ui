package com.glassui.app.notifications

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Each returns false when the notification is gone or refuses the action. */
interface NotificationActions {
    fun open(key: String): Boolean
    fun dismiss(key: String): Boolean
    fun reply(key: String, text: String): Boolean
}

class LiveNotificationActions(
    private val context: Context? = null,
    private val find: (String) -> StatusBarNotification?,
    private val cancel: (String) -> Unit,
) : NotificationActions {
    override fun open(key: String): Boolean {
        val sbn = find(key) ?: return false
        val intent = sbn.notification.contentIntent ?: return false
        if (!send(intent, null)) return false
        // The system does this itself when its own shade is used.
        if (sbn.isClearable && sbn.notification.flags and Notification.FLAG_AUTO_CANCEL != 0) cancel(key)
        return true
    }

    override fun dismiss(key: String): Boolean {
        val sbn = find(key) ?: return false
        if (!sbn.isClearable) return false
        cancel(key)
        return true
    }

    override fun reply(key: String, text: String): Boolean {
        val action = find(key)?.notification?.replyAction() ?: return false
        val inputs = action.remoteInputs
        val results = Bundle().apply {
            inputs.filter { it.allowFreeFormInput }.forEach { putCharSequence(it.resultKey, text) }
        }
        val fill = Intent()
        RemoteInput.addResultsToIntent(inputs, fill, results)
        return send(action.actionIntent, fill)
    }

    private fun send(intent: PendingIntent, fill: Intent?): Boolean {
        val options = ActivityOptions.makeBasic()
            .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
            .toBundle()
        return try {
            intent.send(context, 0, fill, null, null, null, options)
            true
        } catch (e: PendingIntent.CanceledException) {
            false
        }
    }
}

fun Notification.replyAction(): Notification.Action? =
    actions?.firstOrNull { action -> action.remoteInputs?.any { it.allowFreeFormInput } == true }

/** Feeds [NotificationRepository] while the user grants notification access. */
class GlassNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        NotificationRepository.replaceAll(current().map(::toModel))
        connected.value = LiveNotificationActions(
            this,
            find = { key -> current().firstOrNull { it.key == key } },
            cancel = ::cancelNotification,
        )
    }

    override fun onListenerDisconnected() = disconnect()

    override fun onDestroy() {
        disconnect()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = NotificationRepository.upsert(toModel(sbn))

    override fun onNotificationRemoved(sbn: StatusBarNotification) = NotificationRepository.remove(sbn.key)

    private fun disconnect() {
        connected.value = null
        NotificationRepository.replaceAll(emptyList())
    }

    /** Throws or returns null when access was revoked a moment ago. */
    private fun current(): List<StatusBarNotification> =
        runCatching { activeNotifications?.toList() }.getOrNull().orEmpty()

    private fun toModel(sbn: StatusBarNotification): GlassNotification {
        val n = sbn.notification
        val app = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault(sbn.packageName)
        fun extra(name: String) = n.extras.getCharSequence(name)?.toString().orEmpty()
        return GlassNotification(
            key = sbn.key,
            packageName = sbn.packageName,
            appName = app,
            title = extra(Notification.EXTRA_TITLE).ifBlank { app },
            text = extra(Notification.EXTRA_TEXT).ifBlank { extra(Notification.EXTRA_BIG_TEXT) },
            postTime = sbn.postTime,
            clearable = sbn.isClearable,
            isGroupSummary = n.flags and Notification.FLAG_GROUP_SUMMARY != 0,
            groupKey = sbn.groupKey,
            canReply = n.replyAction() != null,
            icon = n.smallIcon,
        )
    }

    companion object {
        private val connected = MutableStateFlow<NotificationActions?>(null)

        /** Null while notification access is off. */
        val actions: StateFlow<NotificationActions?> = connected.asStateFlow()
    }
}
