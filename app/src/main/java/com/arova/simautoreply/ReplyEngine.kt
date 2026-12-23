package com.arova.simautoreply
import android.content.Context
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager

object ReplyEngine {
    private const val PREFS_NAME = "arova_autoreply_prefs"
    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean("enabled", true)
    fun setEnabled(context: Context, value: Boolean) = prefs(context).edit().putBoolean("enabled", value).apply()
    fun getSimSlot(context: Context): Int = prefs(context).getInt("sim_slot", 0)
    fun setSimSlot(context: Context, slot: Int) = prefs(context).edit().putInt("sim_slot", slot).apply()
    fun getKeyword(context: Context): String = prefs(context).getString("keyword", "offer") ?: "offer"
    fun setKeyword(context: Context, keyword: String) = prefs(context).edit().putString("keyword", keyword.trim().lowercase()).apply()
    fun getReplyText(context: Context): String = prefs(context).getString("reply_text", "Namaste! AROVA Digital Tech kade संपर्क साधल्याबद्दल धन्यवाद.") ?: ""
    fun setReplyText(context: Context, text: String) = prefs(context).edit().putString("reply_text", text.trim()).apply()
    fun getCooldownMinutes(context: Context): Long = prefs(context).getLong("cooldown_min", 60L)
    fun setCooldownMinutes(context: Context, minutes: Long) = prefs(context).edit().putLong("cooldown_min", minutes.coerceAtLeast(1L)).apply()
    fun canReply(context: Context, senderKey: String): Boolean = (System.currentTimeMillis() - prefs(context).getLong("last_$senderKey", 0L)) >= getCooldownMinutes(context) * 60_000L
    fun markReplied(context: Context, senderKey: String) = prefs(context).edit().putLong("last_$senderKey", System.currentTimeMillis()).apply()

    fun sendSmsViaSimSlot(context: Context, phoneNumber: String, message: String): Boolean {
        val cleanNumber = phoneNumber.filter { it.isDigit() || it == '+' }
        if (cleanNumber.length < 10 || message.isBlank()) return false
        val subId = resolveSubscriptionId(context, getSimSlot(context))
        val smsManager: SmsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val base = context.getSystemService(SmsManager::class.java)
            if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) base.createForSubscriptionId(subId) else base
        } else {
            @Suppress("DEPRECATION")
            if (subId != SubscriptionManager.INVALID_SUBSCRIPTION_ID) SmsManager.getSmsManagerForSubscriptionId(subId) else SmsManager.getDefault()
        }
        val parts = smsManager.divideMessage(message)
        smsManager.sendMultipartTextMessage(cleanNumber, null, parts, null, null)
        return true
    }

    private fun resolveSubscriptionId(context: Context, simSlot: Int): Int = try {
        context.getSystemService(SubscriptionManager::class.java)?.getActiveSubscriptionInfoForSimSlotIndex(simSlot)?.subscriptionId ?: SubscriptionManager.INVALID_SUBSCRIPTION_ID
    } catch (_: SecurityException) { SubscriptionManager.INVALID_SUBSCRIPTION_ID }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
