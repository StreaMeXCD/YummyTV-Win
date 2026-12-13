package android.content.pm

import android.content.Intent

/** Windows-заглушка PackageManager: разрешения на ПК всегда «выданы». */
object PackageManager {
    const val PERMISSION_GRANTED = 0
    const val PERMISSION_DENIED = -1
    const val FEATURE_LEANBACK = "android.software.leanback"
    const val FEATURE_TOUCHSCREEN = "android.hardware.touchscreen"

    fun hasSystemFeature(name: String): Boolean = false

    fun getLaunchIntentForPackage(packageName: String): Intent? = null

    fun checkPermission(permission: String, packageName: String): Int = PERMISSION_GRANTED

    fun getPackageInfo(packageName: String, flags: Int): PackageInfo = PackageInfo()

    fun getPackageInfo(packageName: String, flags: PackageInfoFlags): PackageInfo = PackageInfo()

    fun getPermissionInfo(permission: String, flags: Int): PermissionInfo = PermissionInfo().apply { name = permission }

    fun isRuntimePermission(permission: String): Boolean = false

    class PackageInfoFlags private constructor(val value: Long) {
        companion object {
            @JvmStatic fun of(value: Long) = PackageInfoFlags(value)
        }
    }

    class NameNotFoundException(message: String? = null) : Exception(message)
}
