package com.example.data.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
import com.example.data.model.SystemTelemetry
import java.util.Locale

class SystemTelemetryProvider(private val context: Context) {

    fun snapshot(): SystemTelemetry {
        val battery = batteryReading()
        val memory = memoryReading()
        val storage = storageReading()
        val network = networkReading()
        val elapsedMs = SystemClock.elapsedRealtime()
        val hours = elapsedMs / 3_600_000L
        val minutes = (elapsedMs % 3_600_000L) / 60_000L
        val manufacturer = Build.MANUFACTURER.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }

        return SystemTelemetry(
            batteryPercent = battery.first,
            isCharging = battery.second,
            memoryUsedPercent = memory.first,
            memoryDetail = memory.second,
            storageUsedPercent = storage.first,
            storageDetail = storage.second,
            networkStatus = network.first,
            isNetworkConnected = network.second,
            deviceModel = "$manufacturer ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            uptimeLabel = "${hours}h ${minutes}m"
        )
    }

    private fun batteryReading(): Pair<Int, Boolean> {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = context.registerReceiver(null, filter) ?: return 0 to false
        val level = sticky.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = sticky.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val state = sticky.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = state == BatteryManager.BATTERY_STATUS_CHARGING ||
            state == BatteryManager.BATTERY_STATUS_FULL
        return pct to charging
    }

    private fun memoryReading(): Pair<Int, String> {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return 0 to "Unavailable"
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalBytes = memInfo.totalMem
        val usedBytes = totalBytes - memInfo.availMem
        val pct = if (totalBytes > 0L) ((usedBytes * 100L) / totalBytes).toInt() else 0
        val gb = 1024.0 * 1024.0 * 1024.0
        val detail = String.format(
            Locale.getDefault(),
            "%.1f / %.1f GB",
            usedBytes / gb,
            totalBytes / gb
        )
        return pct.coerceIn(0, 100) to detail
    }

    private fun storageReading(): Pair<Int, String> {
        return try {
            val stats = StatFs(Environment.getDataDirectory().path)
            val total = stats.totalBytes
            val free = stats.availableBytes
            val used = total - free
            val pct = if (total > 0L) ((used * 100L) / total).toInt() else 0
            val gb = 1024.0 * 1024.0 * 1024.0
            val detail = String.format(
                Locale.getDefault(),
                "%.1f GB free / %.1f GB",
                free / gb,
                total / gb
            )
            pct.coerceIn(0, 100) to detail
        } catch (_: Exception) {
            0 to "Unavailable"
        }
    }

    private fun networkReading(): Pair<String, Boolean> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return "Offline" to false
        val active = cm.activeNetwork ?: return "Offline" to false
        val caps = cm.getNetworkCapabilities(active) ?: return "Offline" to false
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi Linked" to true
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular Linked" to true
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet Linked" to true
            else -> "Connected" to true
        }
    }
}
