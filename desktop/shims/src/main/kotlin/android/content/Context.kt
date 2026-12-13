package android.content

import su.afk.yummy.tv.desktop.shim.DesktopStrings
import java.io.File

/**
 * Windows-заглушка android.content.Context: только то, что используют модули, попавшие в
 * Windows-сборку. Данные приложения лежат в %APPDATA%\YummyTV, кэш — в %LOCALAPPDATA%\YummyTV.
 */
open class Context {
    open val applicationContext: Context get() = this
    open val packageName: String get() = DesktopAppInfo.PACKAGE_NAME

    open val filesDir: File get() = DesktopAppInfo.dataDir.resolve("files").apply { mkdirs() }
    open val cacheDir: File get() = DesktopAppInfo.cacheDir.resolve("cache").apply { mkdirs() }
    open val noBackupFilesDir: File get() = DesktopAppInfo.dataDir.resolve("no_backup").apply { mkdirs() }

    open fun getDatabasePath(name: String): File =
        DesktopAppInfo.dataDir.resolve("databases").apply { mkdirs() }.resolve(name)

    open fun getDir(name: String, mode: Int): File =
        DesktopAppInfo.dataDir.resolve("app_$name").apply { mkdirs() }

    open fun getExternalFilesDir(type: String?): File? =
        DesktopAppInfo.dataDir.resolve(type ?: "external").apply { mkdirs() }

    open fun getString(resId: Int): String = DesktopStrings.get(resId)

    open fun getString(resId: Int, vararg formatArgs: Any?): String = DesktopStrings.format(resId, *formatArgs)

    open fun getText(resId: Int): CharSequence = getString(resId)

    open fun getSharedPreferences(name: String, mode: Int): SharedPreferences = DesktopSharedPreferences.get(name)

    open val contentResolver: ContentResolver get() = ContentResolver

    open val externalCacheDir: File? get() = cacheDir

    open val packageManager: android.content.pm.PackageManager get() = android.content.pm.PackageManager

    /**
     * Контекст с другой локалью: на Windows язык интерфейса один на всё приложение,
     * его переключает [su.afk.yummy.tv.desktop.shim.DesktopStrings.languageOverride].
     */
    open fun createConfigurationContext(config: android.content.res.Configuration): Context = this

    open val resources: android.content.res.Resources get() = android.content.res.Resources

    /** Системные сервисы Android на Windows отсутствуют. */
    open fun getSystemService(name: String): Any? = when (name) {
        CLIPBOARD_SERVICE -> ClipboardManager
        ACTIVITY_SERVICE -> android.app.ActivityManager.instance
        POWER_SERVICE -> android.os.PowerManager.instance
        else -> null
    }

    open fun <T> getSystemService(serviceClass: Class<T>): T? = when (serviceClass) {
        ClipboardManager::class.java -> serviceClass.cast(ClipboardManager)
        android.app.ActivityManager::class.java -> serviceClass.cast(android.app.ActivityManager.instance)
        android.os.PowerManager::class.java -> serviceClass.cast(android.os.PowerManager.instance)
        else -> null
    }

    /**
     * ACTION_VIEW со ссылкой — открыть в браузере; ACTION_SEND — скопировать текст в буфер обмена.
     * Остальное на Windows не поддерживается ([ActivityNotFoundException], как на Android без приложения).
     */
    open fun startActivity(intent: Intent) {
        val target = if (intent.action == Intent.ACTION_CHOOSER) {
            intent.extras.get(Intent.EXTRA_INTENT) as? Intent ?: intent
        } else intent
        when (target.action) {
            Intent.ACTION_VIEW -> {
                val uri = target.data?.toString() ?: throw ActivityNotFoundException("no data")
                if (!uri.startsWith("http://") && !uri.startsWith("https://")) throw ActivityNotFoundException(uri)
                DesktopPlatform.openUrl(uri)
            }
            Intent.ACTION_SEND -> {
                val text = target.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
                    ?: throw ActivityNotFoundException("no text")
                DesktopPlatform.copyToClipboard(text)
                su.afk.yummy.tv.desktop.shim.DesktopToasts.show(DesktopPlatform.copiedMessage())
            }
            else -> throw ActivityNotFoundException(target.action)
        }
    }

    open fun startActivity(intent: Intent, options: android.os.Bundle?) = startActivity(intent)

    companion object {
        const val MODE_PRIVATE = 0
        const val CLIPBOARD_SERVICE = "clipboard"
        const val CONNECTIVITY_SERVICE = "connectivity"
        const val NOTIFICATION_SERVICE = "notification"
        const val AUDIO_SERVICE = "audio"
        const val POWER_SERVICE = "power"
        const val ACTIVITY_SERVICE = "activity"
    }
}

/** Единственный контекст Windows-приложения. */
object DesktopApplicationContext : Context()

/** Каталоги и идентификатор Windows-приложения. */
object DesktopAppInfo {
    const val PACKAGE_NAME = "su.afk.yummy.tv.desktop"
    const val APP_DIR_NAME = "YummyTV"

    val dataDir: File by lazy {
        val base = System.getenv("APPDATA")?.let(::File) ?: File(System.getProperty("user.home"), ".yummytv")
        base.resolve(APP_DIR_NAME).apply { mkdirs() }
    }

    val cacheDir: File by lazy {
        val base = System.getenv("LOCALAPPDATA")?.let(::File) ?: File(System.getProperty("user.home"), ".yummytv")
        base.resolve(APP_DIR_NAME).apply { mkdirs() }
    }
}
