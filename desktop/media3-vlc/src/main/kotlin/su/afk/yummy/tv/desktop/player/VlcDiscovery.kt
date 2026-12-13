package su.afk.yummy.tv.desktop.player

import uk.co.caprica.vlcj.factory.discovery.NativeDiscovery
import uk.co.caprica.vlcj.factory.discovery.strategy.NativeDiscoveryStrategy
import uk.co.caprica.vlcj.factory.discovery.strategy.WindowsNativeDiscoveryStrategy
import java.io.File

/**
 * Поиск libvlc. Сначала — копия VLC, которую установщик кладёт рядом с приложением
 * (`<app>/app/resources/vlc`), затем — установленный в системе VLC.
 */
internal object VlcDiscovery {

    /** Папка встроенного VLC: из установщика (Compose) или явно заданная `-Dyummytv.vlcDir`. */
    val bundledDir: File?
        get() = listOfNotNull(
            System.getProperty("yummytv.vlcDir"),
            System.getProperty("compose.application.resources.dir")?.let { "$it${File.separator}vlc" },
        ).map(::File).firstOrNull { File(it, "libvlc.dll").isFile }

    fun create(): NativeDiscovery = NativeDiscovery(BundledStrategy(), WindowsNativeDiscoveryStrategy())

    private class BundledStrategy : NativeDiscoveryStrategy {
        private val windows = WindowsNativeDiscoveryStrategy()
        override fun supported(): Boolean = bundledDir != null
        override fun discover(): String? = bundledDir?.absolutePath
        override fun onFound(path: String): Boolean = true
        override fun onSetPluginPath(path: String): Boolean = windows.onSetPluginPath(path)
    }
}
