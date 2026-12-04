package com.anasxon.win11launcher

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.ContextCompat

class SystemControlHelper(private val context: Context) {

    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    fun isWifiEnabled(): Boolean {
        return try {
            wifiManager?.isWifiEnabled == true
        } catch (_: Throwable) {
            false
        }
    }

    fun isWifiConnected(): Boolean {
        return try {
            val network = connectivityManager?.activeNetwork ?: return false
            val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        } catch (_: Throwable) {
            false
        }
    }

    fun openWifiPanel() {
        val intents = listOf(
            Intent(Settings.Panel.ACTION_WIFI),
            Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY),
            Intent(Settings.ACTION_WIFI_SETTINGS)
        )
        launchFirstAvailable(intents, "Wi-Fi sozlamalari ochilmadi")
    }

    fun openWifiFullSettings() {
        launchFirstAvailable(listOf(Intent(Settings.ACTION_WIFI_SETTINGS)), "Wi-Fi sozlamalari ochilmadi")
    }

    fun isBluetoothEnabled(): Boolean {
        return try {
            val adapter: BluetoothAdapter? = bluetoothManager?.adapter
            adapter?.isEnabled == true
        } catch (_: Throwable) {
            false
        }
    }

    fun hasBluetoothConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun toggleOrOpenBluetooth(activity: Activity, requestPermissionCode: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasBluetoothConnectPermission()) {
            activity.requestPermissions(arrayOf(Manifest.permission.BLUETOOTH_CONNECT), requestPermissionCode)
            return
        }
        // Android 13+ blocks programmatic BluetoothAdapter.enable/disable for normal apps -> open Bluetooth settings smoothly
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            openBluetoothSettings()
            return
        }
        try {
            val adapter = bluetoothManager?.adapter
            if (adapter != null) {
                @Suppress("DEPRECATION")
                val ok = if (adapter.isEnabled) adapter.disable() else adapter.enable()
                if (!ok) openBluetoothSettings()
            } else {
                openBluetoothSettings()
            }
        } catch (_: SecurityException) {
            openBluetoothSettings()
        }
    }

    fun openBluetoothSettings() {
        launchFirstAvailable(
            listOf(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)),
            "Bluetooth sozlamalari ochilmadi"
        )
    }

    fun openScreenCast() {
        val candidates = listOf(
            // Standard Android Cast / Wireless Display
            Intent(Settings.ACTION_CAST_SETTINGS),
            Intent("android.settings.WIFI_DISPLAY_SETTINGS"),
            // Xiaomi MIUI / HyperOS Wireless Display & Mi Cast
            Intent().setComponent(
                ComponentName("com.android.settings", "com.android.settings.wfd.WifiDisplaySettings")
            ),
            Intent().setComponent(
                ComponentName("com.android.settings", "com.android.settings.Settings\$WifiDisplaySettingsActivity")
            ),
            Intent().setComponent(
                ComponentName("com.milink.service", "com.milink.ui.MiracastActivity")
            ),
            Intent().setComponent(
                ComponentName("com.xiaomi.mirror", "com.xiaomi.mirror.MainActivity")
            ),
            Intent(Settings.ACTION_DISPLAY_SETTINGS)
        )
        launchFirstAvailable(candidates, "Ekran uzatish (Cast) sozlamasi topilmadi")
    }

    fun openAirplaneSettings() {
        launchFirstAvailable(
            listOf(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)),
            "Avia rejim sozlamalari ochilmadi"
        )
    }

    fun isAirplaneModeOn(): Boolean {
        return try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        } catch (_: Throwable) {
            false
        }
    }

    fun isAutoRotateOn(): Boolean {
        return try {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1) == 1
        } catch (_: Throwable) {
            true
        }
    }

    fun toggleAutoRotate(): Boolean {
        if (!Settings.System.canWrite(context)) {
            requestWriteSettingsPermission()
            return false
        }
        return try {
            val next = if (isAutoRotateOn()) 0 else 1
            Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, next)
            true
        } catch (_: Throwable) {
            false
        }
    }

    fun getBrightnessPercent(): Int {
        return try {
            val value = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 140)
            ((value.coerceIn(10, 255) - 10) * 100) / 245
        } catch (_: Throwable) {
            55
        }
    }

    fun setBrightnessPercent(activity: Activity, percent: Int) {
        val clamped = percent.coerceIn(2, 100)
        // Always update window brightness immediately for instant visual feedback
        val lp = activity.window.attributes
        lp.screenBrightness = clamped / 100f
        activity.window.attributes = lp

        if (Settings.System.canWrite(context)) {
            try {
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS_MODE,
                    Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                )
                val raw = (10 + (clamped * 245) / 100).coerceIn(10, 255)
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, raw)
            } catch (_: Throwable) {
            }
        }
    }

    fun canWriteSystemSettings(): Boolean = Settings.System.canWrite(context)

    fun requestWriteSettingsPermission() {
        try {
            Toast.makeText(
                context,
                "Yorqinlik va avto-burilishni boshqarish uchun ruxsat bering",
                Toast.LENGTH_SHORT
            ).show()
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun getMediaVolumePercent(): Int {
        val am = audioManager ?: return 50
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        return (cur * 100) / max
    }

    fun setMediaVolumePercent(percent: Int) {
        val am = audioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) * max) + 50) / 100
        try {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target.coerceIn(0, max), 0)
        } catch (_: Throwable) {
        }
    }

    fun getBatteryInfo(): Pair<Int, Boolean> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        return pct to charging
    }

    fun openDisplaySettings() {
        launchFirstAvailable(listOf(Intent(Settings.ACTION_DISPLAY_SETTINGS)), "Ekran sozlamalari ochilmadi")
    }

    fun openDeviceSettings() {
        launchFirstAvailable(listOf(Intent(Settings.ACTION_SETTINGS)), "Sozlamalar ochilmadi")
    }

    fun openRecentsOrAppSwitcher(activity: Activity) {
        try {
            activity.startActivity(Intent("com.android.systemui.TOGGLE_RECENTS"))
        } catch (_: Throwable) {
            Toast.makeText(
                context,
                "Oxirgi ilovalar uchun ekran pastidan tepaga suring",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun launchFirstAvailable(intents: List<Intent>, errorMessage: String) {
        for (intent in intents) {
            try {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (intent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(intent)
                    return
                }
            } catch (_: Throwable) {
            }
        }
        Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
    }
}
