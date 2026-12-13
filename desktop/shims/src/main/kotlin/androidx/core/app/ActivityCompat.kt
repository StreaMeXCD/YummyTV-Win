package androidx.core.app

import android.app.Activity

/** На Windows разрешений Android нет: объяснять пользователю нечего. */
object ActivityCompat {
    @JvmStatic
    fun shouldShowRequestPermissionRationale(activity: Activity, permission: String): Boolean = false
}