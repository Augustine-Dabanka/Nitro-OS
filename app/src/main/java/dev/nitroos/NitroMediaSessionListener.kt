package dev.nitroos

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification

/**
 * Permission bridge for media sessions and explicitly enabled ongoing activity cards.
 *
 * Activity cards deliberately inspect only isOngoing, category, package name and key.
 * Notification extras, titles, text, images, people, actions and remote views are never read.
 */
class NitroMediaSessionListener : NotificationListenerService() {
    private var refreshReceiverRegistered = false

    private val refreshReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_REFRESH_ACTIVITIES) refreshActiveActivities()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        registerRefreshReceiver()
        refreshActiveActivities()
    }

    override fun onListenerDisconnected() {
        unregisterRefreshReceiver()
        NitroOngoingActivityStore.clear()
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!activityCardsEnabled()) {
            NitroOngoingActivityStore.clear()
            return
        }
        val card = toActivityCard(sbn)
        if (card == null) NitroOngoingActivityStore.remove(sbn.key)
        else NitroOngoingActivityStore.upsert(card)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        NitroOngoingActivityStore.remove(sbn.key)
    }

    private fun refreshActiveActivities() {
        if (!activityCardsEnabled()) {
            NitroOngoingActivityStore.clear()
            return
        }
        val active = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
        NitroOngoingActivityStore.replace(active.mapNotNull(::toActivityCard))
    }

    private fun toActivityCard(sbn: StatusBarNotification): NitroOngoingActivityCard? {
        if (!sbn.isOngoing) return null
        val category = sbn.notification.category ?: return null
        val categoryLabel = when (category) {
            Notification.CATEGORY_NAVIGATION -> "Navigation"
            Notification.CATEGORY_CALL -> "Call"
            Notification.CATEGORY_PROGRESS -> "Progress"
            Notification.CATEGORY_SERVICE -> "Background activity"
            else -> return null
        }
        val appName = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        }.getOrDefault(sbn.packageName)
        return NitroOngoingActivityCard(
            key = sbn.key,
            appName = appName,
            categoryLabel = categoryLabel,
            postedAt = sbn.postTime
        )
    }

    private fun activityCardsEnabled(): Boolean =
        getSharedPreferences("nitro_live_hub", MODE_PRIVATE)
            .getBoolean(KEY_ACTIVITY_CARDS_ENABLED, false)

    private fun registerRefreshReceiver() {
        if (refreshReceiverRegistered) return
        val filter = IntentFilter(ACTION_REFRESH_ACTIVITIES)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(refreshReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(refreshReceiver, filter)
        }
        refreshReceiverRegistered = true
    }

    private fun unregisterRefreshReceiver() {
        if (!refreshReceiverRegistered) return
        runCatching { unregisterReceiver(refreshReceiver) }
        refreshReceiverRegistered = false
    }

    companion object {
        private const val ACTION_REFRESH_ACTIVITIES = "dev.nitroos.action.REFRESH_ONGOING_ACTIVITIES"
        private const val KEY_ACTIVITY_CARDS_ENABLED = "ongoing_activity_cards_enabled"

        fun requestRefresh(context: Context) {
            context.sendBroadcast(
                Intent(ACTION_REFRESH_ACTIVITIES).setPackage(context.packageName)
            )
        }
    }
}
