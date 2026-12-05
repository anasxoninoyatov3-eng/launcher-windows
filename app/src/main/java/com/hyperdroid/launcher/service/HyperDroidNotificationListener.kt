package com.hyperdroid.launcher.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.hyperdroid.launcher.data.ActiveNotificationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

class HyperDroidNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceRef = WeakReference(this)
        _isConnected.value = true
        publishActiveNotifications()
    }

    override fun onListenerDisconnected() {
        _isConnected.value = false
        serviceRef = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        publishActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        publishActiveNotifications()
    }

    private fun publishActiveNotifications() {
        val raw = runCatching { activeNotifications }.getOrNull() ?: return
        val pm = packageManager

        val mapped = raw
            .asSequence()
            .filter { sbn ->
                val notification = sbn.notification ?: return@filter false
                val isGroupSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
                !isGroupSummary
            }
            .mapNotNull { sbn ->
                val notification = sbn.notification ?: return@mapNotNull null
                val extras = notification.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = (
                    extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                        ?: extras?.getCharSequence(Notification.EXTRA_TEXT)
                        ?: extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)
                    )?.toString()?.trim().orEmpty()

                if (title.isEmpty() && text.isEmpty()) return@mapNotNull null

                val pkg = sbn.packageName
                val appLabel = appLabelCache.getOrPut(pkg) {
                    runCatching {
                        val appInfo = pm.getApplicationInfo(pkg, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    }.getOrDefault(pkg)
                }

                val iconBitmap = appIconCache.getOrPut(pkg) {
                    runCatching {
                        val drawable = pm.getApplicationIcon(pkg)
                        drawableToImageBitmap(drawable, 64)
                    }.getOrNull() ?: ImageBitmap(1, 1)
                }.takeIf { it.width > 1 }

                ActiveNotificationItem(
                    key = sbn.key,
                    packageName = pkg,
                    appName = appLabel,
                    appIcon = iconBitmap,
                    title = title.ifEmpty { appLabel },
                    text = text,
                    postTime = sbn.postTime,
                    isClearable = sbn.isClearable,
                    contentIntent = notification.contentIntent
                )
            }
            .sortedByDescending { it.postTime }
            .toList()

        _notifications.value = mapped
    }

    private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val bmp = drawable.bitmap
            return if (bmp.width == sizePx && bmp.height == sizePx) {
                bmp.asImageBitmap()
            } else {
                Bitmap.createScaledBitmap(bmp, sizePx, sizePx, true).asImageBitmap()
            }
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }

    companion object {
        private var serviceRef: WeakReference<HyperDroidNotificationListener>? = null
        private val appLabelCache = ConcurrentHashMap<String, String>()
        private val appIconCache = ConcurrentHashMap<String, ImageBitmap>()

        private val _notifications = MutableStateFlow<List<ActiveNotificationItem>>(emptyList())
        val notifications: StateFlow<List<ActiveNotificationItem>> = _notifications.asStateFlow()

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun refreshFromService() {
            serviceRef?.get()?.publishActiveNotifications()
        }

        fun dismissNotification(key: String) {
            val service = serviceRef?.get() ?: return
            runCatching { service.cancelNotification(key) }
        }

        fun clearAllClearable() {
            val service = serviceRef?.get() ?: return
            _notifications.value
                .filter { it.isClearable }
                .forEach { item ->
                    runCatching { service.cancelNotification(item.key) }
                }
        }

        fun isAccessGranted(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val component = ComponentName(context, HyperDroidNotificationListener::class.java)
            return flat.split(":").any { entry ->
                ComponentName.unflattenFromString(entry) == component
            }
        }
    }
}
