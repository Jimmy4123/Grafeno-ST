package com.example.core.device

import android.app.ActivityManager
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Lightweight cached device tier and accessibility motion helpers.
 * Never disables features—only guides cache/buffer budgets and honors
 * system "Remove animations" (ANIMATOR_DURATION_SCALE == 0).
 */
object DevicePerformance {
    private const val CONSTRAINED_RAM_THRESHOLD_BYTES = 3_750L * 1024L * 1024L // ~3.5 GB

    @Volatile
    private var cachedIsLowRam: Boolean? = null

    @Volatile
    private var cachedIsConstrainedRam: Boolean? = null

    fun isLowRamDevice(context: Context): Boolean {
        cachedIsLowRam?.let { return it }
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        return (am?.isLowRamDevice == true).also { cachedIsLowRam = it }
    }

    /**
     * True on Android Go / low-RAM flagged devices OR phones with ~3.5 GB or less total RAM
     * (many budget devices report isLowRamDevice == false despite tight memory pressure).
     */
    fun isConstrainedMemoryDevice(context: Context): Boolean {
        cachedIsConstrainedRam?.let { return it }
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am?.isLowRamDevice == true) {
            cachedIsConstrainedRam = true
            return true
        }
        val totalMem = runCatching {
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            info.totalMem
        }.getOrDefault(0L)
        val constrained = totalMem in 1L..CONSTRAINED_RAM_THRESHOLD_BYTES
        cachedIsConstrainedRam = constrained
        return constrained
    }

    fun isReducedMotionEnabled(context: Context): Boolean {
        return runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Observes the system animation scale so infinite decorative animations respect
 * Android's "Remove animations" accessibility setting.
 */
@Composable
fun rememberPrefersReducedMotion(): Boolean {
    val context = LocalContext.current
    var reduced by remember(context) {
        mutableStateOf(DevicePerformance.isReducedMotionEnabled(context))
    }
    DisposableEffect(context) {
        val resolver = context.contentResolver
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = DevicePerformance.isReducedMotionEnabled(context)
            }
        }
        runCatching {
            resolver.registerContentObserver(uri, false, observer)
        }
        onDispose {
            runCatching {
                resolver.unregisterContentObserver(observer)
            }
        }
    }
    return reduced
}
