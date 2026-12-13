package android.content.pm

/** Windows-версия PackageInfo: версия — из BuildConfig Windows-сборки (см. DesktopAppVersion). */
class PackageInfo {
    @JvmField var packageName: String = android.content.DesktopAppInfo.PACKAGE_NAME
    @JvmField var versionName: String? = DesktopAppVersion.name
    @Suppress("DEPRECATION")
    @JvmField var versionCode: Int = DesktopAppVersion.code.toInt()
    @JvmField var firstInstallTime: Long = DesktopAppVersion.firstStartMillis
    @JvmField var lastUpdateTime: Long = DesktopAppVersion.firstStartMillis
    val longVersionCode: Long get() = DesktopAppVersion.code
}

object DesktopAppVersion {
    @Volatile var name: String = "1.0"
    @Volatile var code: Long = 1
    val firstStartMillis: Long by lazy {
        val prefs = android.content.DesktopSharedPreferences.get("desktop_device")
        prefs.getLong("first_start", 0L).takeIf { it > 0 } ?: System.currentTimeMillis().also {
            prefs.edit().putLong("first_start", it).commit()
        }
    }
}
