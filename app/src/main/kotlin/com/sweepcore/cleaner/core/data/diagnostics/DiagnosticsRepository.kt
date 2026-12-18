package com.sweepcore.cleaner.core.data.diagnostics

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import com.sweepcore.cleaner.core.model.NetworkDiagnosticsSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale

class DiagnosticsRepository(private val context: Context) {

    suspend fun measureNetworkDiagnostics(): NetworkDiagnosticsSnapshot = withContext(Dispatchers.IO) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val active = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(active)

        val vpnActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCell = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

        val transportLabel = when {
            caps == null -> "Offline"
            isWifi -> "Wi-Fi"
            isCell -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }

        var linkSpeed = 0
        var signalDbm = 0
        var freqMhz = 0

        if (isWifi) {
            val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                caps?.transportInfo as? WifiInfo
            } else {
                null
            } ?: run {
                @Suppress("DEPRECATION")
                (context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.connectionInfo
            }
            if (wifiInfo != null) {
                linkSpeed = wifiInfo.linkSpeed.coerceAtLeast(0)
                signalDbm = wifiInfo.rssi
                freqMhz = wifiInfo.frequency
            }
        }

        val linkDetails = buildString {
            if (isWifi && freqMhz > 0) {
                val band = if (freqMhz >= 4900) "5/6 GHz" else "2.4 GHz"
                append("$band ($freqMhz MHz)")
            } else if (isCell) {
                append("Mobile Radio")
            } else if (caps == null) {
                append("No active network")
            } else {
                append("Active transport")
            }
            if (vpnActive) append(" • VPN Tunnel")
        }

        val dnsLatency = if (caps != null) {
            runCatching {
                val t0 = System.nanoTime()
                InetAddress.getByName("dns.google")
                ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            }.getOrDefault(-1L)
        } else -1L

        val tcpLatency = if (caps != null) {
            runCatching {
                val t0 = System.nanoTime()
                Socket().use { s ->
                    s.connect(InetSocketAddress("1.1.1.1", 443), 2500)
                }
                ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(1L)
            }.getOrDefault(-1L)
        } else -1L

        NetworkDiagnosticsSnapshot(
            transportLabel = transportLabel,
            linkDetails = linkDetails,
            linkSpeedMbps = linkSpeed,
            signalDbm = signalDbm,
            vpnActive = vpnActive,
            dnsLatencyMs = dnsLatency,
            tcpLatencyMs = tcpLatency
        )
    }

    fun triggerVibrationTest(): Boolean {
        return runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) return false
            val effect = VibrationEffect.createWaveform(longArrayOf(0, 90, 70, 140), -1)
            vibrator.vibrate(effect)
            true
        }.getOrDefault(false)
    }

    fun observeLiveSensors(): Flow<Map<String, String>> = callbackFlow {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val watchedTypes = listOf(
            Sensor.TYPE_ACCELEROMETER to "Accelerometer",
            Sensor.TYPE_GYROSCOPE to "Gyroscope",
            Sensor.TYPE_LIGHT to "Ambient Light",
            Sensor.TYPE_PROXIMITY to "Proximity",
            Sensor.TYPE_MAGNETIC_FIELD to "Magnetometer"
        )
        val readings = linkedMapOf<String, String>()
        val sensors = watchedTypes.mapNotNull { (type, label) ->
            sm.getDefaultSensor(type)?.also {
                readings[label] = "Waiting..."
            }?.let { it to label }
        }
        trySend(readings.toMap())

        var lastEmit = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val label = sensors.firstOrNull { it.first.type == event.sensor.type }?.second ?: return
                val summary = when (event.sensor.type) {
                    Sensor.TYPE_LIGHT -> String.format(Locale.US, "%.1f lx", event.values[0])
                    Sensor.TYPE_PROXIMITY -> String.format(Locale.US, "%.1f cm", event.values[0])
                    else -> String.format(
                        Locale.US,
                        "X %.2f  Y %.2f  Z %.2f",
                        event.values.getOrElse(0) { 0f },
                        event.values.getOrElse(1) { 0f },
                        event.values.getOrElse(2) { 0f }
                    )
                }
                readings[label] = summary
                val now = System.currentTimeMillis()
                if (now - lastEmit >= 180L) {
                    lastEmit = now
                    trySend(readings.toMap())
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensors.forEach { (sensor, _) ->
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        }

        awaitClose {
            sm.unregisterListener(listener)
        }
    }

    fun openOemSecuritySettings() {
        val pm = context.packageManager
        val oemCandidates = listOf(
            "com.oplus.safecenter",
            "com.coloros.safecenter",
            "com.oneplus.security"
        )
        for (pkg in oemCandidates) {
            val launch = pm.getLaunchIntentForPackage(pkg)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return
            }
        }
        context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openDataUsageSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Intent(Settings.ACTION_DATA_USAGE_SETTINGS)
        } else {
            Intent(Settings.ACTION_WIRELESS_SETTINGS)
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
