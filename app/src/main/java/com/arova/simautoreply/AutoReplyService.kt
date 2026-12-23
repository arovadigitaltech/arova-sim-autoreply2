package com.arova.simautoreply
import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class AutoReplyService : NotificationListenerService() {
    private val supportedPackages = setOf("com.google.android.apps.messaging", "com.whatsapp", "com.whatsapp.w4b")

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        if (!ReplyEngine.isEnabled(this) || sbn.packageName !in supportedPackages) return
        val extras = sbn.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val keyword = ReplyEngine.getKeyword(this)
        if (keyword.isNotEmpty() && !"$title $text".lowercase().contains(keyword)) return
        val senderKey = "${sbn.packageName}:${title.trim()}"
        if (!ReplyEngine.canReply(this, senderKey)) return
        val replyText = ReplyEngine.getReplyText(this)
        if (replyText.isBlank()) return

        var sent = false
        if (sbn.packageName == "com.whatsapp" || sbn.packageName == "com.whatsapp.w4b") {
            sent = sendWhatsAppQuickReply(sbn.notification, replyText)
        }
        if (!sent && title.any { it.isDigit() }) {
            sent = try { ReplyEngine.sendSmsViaSimSlot(this, title, replyText) } catch (_: SecurityException) { false }
        }
        if (sent) ReplyEngine.markReplied(this, senderKey)
    }

    private fun sendWhatsAppQuickReply(notification: Notification, replyText: String): Boolean {
        val actions = notification.actions ?: return false
        for (action in actions) {
            val remoteInputs = action.remoteInputs ?: continue
            if (remoteInputs.isEmpty()) continue
            val bundle = Bundle().apply { remoteInputs.forEach { putCharSequence(it.resultKey, replyText) } }
            val intent = Intent().apply { RemoteInput.addResultsToIntent(remoteInputs, this, bundle) }
            return try { action.actionIntent.send(this, 0, intent); true } catch (_: Exception) { false }
        }
        return false
    }
}
