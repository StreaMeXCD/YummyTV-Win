package su.afk.yummy.tv.desktop.platform

import com.sun.jna.Native
import com.sun.jna.win32.StdCallLibrary
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Не даёт Windows погасить экран и уйти в сон (SetThreadExecutionState), пока есть хотя бы один
 * держатель: идёт видео или долгий импорт. Флаг ставится из одного выделенного потока —
 * SetThreadExecutionState действует для вызвавшего потока.
 */
object DesktopKeepAwake {

    private interface Kernel32 : StdCallLibrary {
        fun SetThreadExecutionState(flags: Int): Int
    }

    private const val ES_CONTINUOUS = 0x80000000.toInt()
    private const val ES_SYSTEM_REQUIRED = 0x00000001
    private const val ES_DISPLAY_REQUIRED = 0x00000002

    private val kernel32: Kernel32? by lazy { runCatching { Native.load("kernel32", Kernel32::class.java) }.getOrNull() }
    private val executor = Executors.newSingleThreadExecutor { Thread(it, "yummytv-keep-awake").apply { isDaemon = true } }
    private val holders = AtomicInteger(0)

    fun acquire(): Any {
        if (holders.incrementAndGet() == 1) {
            executor.execute { kernel32?.SetThreadExecutionState(ES_CONTINUOUS or ES_SYSTEM_REQUIRED or ES_DISPLAY_REQUIRED) }
        }
        return Any()
    }

    fun release(@Suppress("UNUSED_PARAMETER") token: Any) {
        if (holders.decrementAndGet() == 0) {
            executor.execute { kernel32?.SetThreadExecutionState(ES_CONTINUOUS) }
        }
    }
}
