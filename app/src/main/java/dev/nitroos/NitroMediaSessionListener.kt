package dev.nitroos

import android.service.notification.NotificationListenerService

/**
 * Android permission bridge for third-party media sessions.
 *
 * Nitro deliberately does not inspect posted notification content. Android requires
 * an enabled notification listener to enumerate other apps' MediaSession instances.
 * Media metadata and transport controls are accessed through MediaSessionManager.
 */
class NitroMediaSessionListener : NotificationListenerService()
