package android.app

import android.content.Context
import android.content.ContextWrapper
import android.content.DesktopApplicationContext

/** Windows-заглушка Activity: окна Activity на Windows нет, код ищет её через ContextWrapper и получает null. */
open class Activity : ContextWrapper(DesktopApplicationContext) {
    val window: android.view.Window = android.view.Window()
    var requestedOrientation: Int = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    open fun finish() = Unit
    open fun recreate() = Unit
    open val isFinishing: Boolean get() = false
}

/** Windows-версия ActivityManager: только объём памяти. */
class ActivityManager {
    val isLowRamDevice: Boolean get() = false

    fun getMemoryInfo(outInfo: MemoryInfo) {
        val bean = java.lang.management.ManagementFactory.getOperatingSystemMXBean()
        val total = (bean as? com.sun.management.OperatingSystemMXBean)?.totalMemorySize ?: 8L shl 30
        val free = (bean as? com.sun.management.OperatingSystemMXBean)?.freeMemorySize ?: 4L shl 30
        outInfo.totalMem = total
        outInfo.availMem = free
        outInfo.lowMemory = false
    }

    class MemoryInfo {
        @JvmField var totalMem: Long = 0
        @JvmField var availMem: Long = 0
        @JvmField var threshold: Long = 0
        @JvmField var lowMemory: Boolean = false
    }

    companion object {
        internal val instance = ActivityManager()
    }
}

@Suppress("unused")
private fun Context.unused() = Unit
