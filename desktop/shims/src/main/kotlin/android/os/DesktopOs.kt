package android.os

/** Windows-заглушка android.os.Build: «устройство» — ПК под Windows. */
object Build {
    @JvmField val MANUFACTURER: String = "PC"
    @JvmField val BRAND: String = "Windows"
    @JvmField val MODEL: String = System.getProperty("os.name") ?: "Windows"
    @JvmField val DEVICE: String = "desktop"
    @JvmField val PRODUCT: String = "desktop"
    @JvmField val HARDWARE: String = System.getProperty("os.arch") ?: "x86_64"
    @JvmField val FINGERPRINT: String = "desktop"
    /** Пусто: Alloha собирает из Build «User-Agent Android WebView» и при пустом ID берёт свой запасной. */
    @JvmField val ID: String = ""
    @JvmField val SUPPORTED_ABIS: Array<String> = arrayOf("x86_64")

    object VERSION {
        /** Новые Android-API на Windows всё равно не вызываются (файлы с ними исключены). */
        @JvmField val SDK_INT: Int = 36
        @JvmField val RELEASE: String = System.getProperty("os.version") ?: ""
    }

    object VERSION_CODES {
        const val N = 24
        const val N_MR1 = 25
        const val O = 26
        const val O_MR1 = 27
        const val P = 28
        const val Q = 29
        const val R = 30
        const val S = 31
        const val S_V2 = 32
        const val TIRAMISU = 33
        const val UPSIDE_DOWN_CAKE = 34
        const val VANILLA_ICE_CREAM = 35
        const val BAKLAVA = 36
    }
}

object SystemClock {
    private val start = System.nanoTime()

    @JvmStatic fun elapsedRealtime(): Long = (System.nanoTime() - start) / 1_000_000

    @JvmStatic fun elapsedRealtimeNanos(): Long = System.nanoTime() - start

    @JvmStatic fun uptimeMillis(): Long = elapsedRealtime()
}
