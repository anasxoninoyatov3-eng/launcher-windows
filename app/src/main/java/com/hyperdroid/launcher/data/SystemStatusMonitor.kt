package com.hyperdroid.launcher.data

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SystemStatusMonitor(private val context: Context) {

    fun observeStatus(): Flow<SystemTrayState> = callbackFlow {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val wifiManager =
            context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        val audioManager =
            context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val bluetoothManager =
            context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val batteryManager =
            context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val cameraManager =
            context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

        val controlManager = SystemControlManager(context)
        val flashCameraId = controlManager.findFlashlightCameraId()
        var torchOn = false

        fun snapshot(batteryIntent: Intent? = null): SystemTrayState {
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1

            val batteryPct = if (level >= 0 && scale > 0) {
                (level * 100) / scale
            } else {
                batteryManager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    ?.coerceIn(0, 100) ?: 100
            }

            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL ||
                (batteryManager?.isCharging == true)

            val activeNetwork = connectivityManager?.activeNetwork
            val caps = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
            val hasWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
            val hasNet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            val wifiEnabled = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(hasWifi)

            val btEnabled = runCatching {
                bluetoothManager?.adapter?.isEnabled == true
            }.getOrDefault(false)

            val airplaneOn = runCatching {
                Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
            }.getOrDefault(false)

            val autoRotateOn = runCatching {
                Settings.System.getInt(
                    context.contentResolver,
                    Settings.System.ACCELEROMETER_ROTATION,
                    0
                ) == 1
            }.getOrDefault(false)

            val brightnessRaw = runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            }.getOrDefault(128)
            val brightnessFraction = (brightnessRaw / 255f).coerceIn(0.02f, 1f)

            val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
            val curVol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
            val volPct = if (maxVol > 0) (curVol * 100) / maxVol else 0
            val isMuted = runCatching {
                audioManager?.isStreamMute(AudioManager.STREAM_MUSIC) == true || curVol == 0
            }.getOrDefault(volPct == 0)

            val now = Date()
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            val dateFormat = SimpleDateFormat("dd.MM.yyyy", Locale.getDefault())
            val fullDateFormat = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())

            return SystemTrayState(
                batteryPercent = batteryPct,
                isCharging = isCharging,
                isWifiConnected = hasWifi,
                isWifiEnabled = wifiEnabled,
                isNetworkConnected = hasNet,
                isBluetoothEnabled = btEnabled,
                isAirplaneModeOn = airplaneOn,
                isFlashlightOn = torchOn,
                isFlashlightAvailable = flashCameraId != null,
                isAutoRotateOn = autoRotateOn,
                canWriteSystemSettings = Settings.System.canWrite(context),
                brightnessFraction = brightnessFraction,
                volumeLevel = curVol,
                maxVolumeLevel = maxVol,
                volumePercent = volPct,
                isMuted = isMuted,
                timeText = timeFormat.format(now),
                dateText = dateFormat.format(now),
                fullDateText = fullDateFormat.format(now)
            )
        }

        val stickyFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val initialBattery = ContextCompat.registerReceiver(
            context,
            null,
            stickyFilter,
            ContextCompat.RECEIVER_EXPORTED
        )
        trySend(snapshot(initialBattery))

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val batIntent = if (intent?.action == Intent.ACTION_BATTERY_CHANGED) {
                    intent
                } else {
                    ContextCompat.registerReceiver(
                        context,
                        null,
                        stickyFilter,
                        ContextCompat.RECEIVER_EXPORTED
                    )
                }
                trySend(snapshot(batIntent))
            }
        }

        val intentFilter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction("android.media.VOLUME_CHANGED_ACTION")
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            intentFilter,
            ContextCompat.RECEIVER_EXPORTED
        )

        val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                val bat = ContextCompat.registerReceiver(
                    context,
                    null,
                    stickyFilter,
                    ContextCompat.RECEIVER_EXPORTED
                )
                trySend(snapshot(bat))
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
                false,
                settingsObserver
            )
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
                false,
                settingsObserver
            )
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.AIRPLANE_MODE_ON),
                false,
                settingsObserver
            )
        }

        val torchCallback = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                if (cameraId == flashCameraId) {
                    torchOn = enabled
                    val bat = ContextCompat.registerReceiver(
                        context,
                        null,
                        stickyFilter,
                        ContextCompat.RECEIVER_EXPORTED
                    )
                    trySend(snapshot(bat))
                }
            }
        }
        if (flashCameraId != null) {
            runCatching {
                cameraManager?.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            }
        }

        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(snapshot())
            }

            override fun onLost(network: Network) {
                trySend(snapshot())
            }

            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                trySend(snapshot())
            }
        }
        runCatching { connectivityManager?.registerDefaultNetworkCallback(networkCallback) }

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
            runCatching { context.contentResolver.unregisterContentObserver(settingsObserver) }
            runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
            runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        }
    }
}
