package android.provider

import android.content.ContentResolver
import android.content.DesktopSharedPreferences
import java.util.UUID

/** Windows-версия android.provider.Settings: системные настройки по умолчанию и id установки. */
object Settings {
    const val ACTION_APPLICATION_DETAILS_SETTINGS = "android.settings.APPLICATION_DETAILS_SETTINGS"
    const val ACTION_APP_NOTIFICATION_SETTINGS = "android.settings.APP_NOTIFICATION_SETTINGS"
    const val EXTRA_APP_PACKAGE = "android.provider.extra.APP_PACKAGE"

    object Global {
        const val ANIMATOR_DURATION_SCALE = "animator_duration_scale"
        const val TRANSITION_ANIMATION_SCALE = "transition_animation_scale"

        @JvmStatic fun getFloat(cr: ContentResolver?, name: String, def: Float): Float = def
        @JvmStatic fun getFloat(cr: ContentResolver?, name: String): Float = 1f
    }

    class SettingNotFoundException(name: String) : Exception(name)

    object System {
        const val SCREEN_BRIGHTNESS = "screen_brightness"
        const val SCREEN_BRIGHTNESS_MODE = "screen_brightness_mode"

        @JvmStatic fun getInt(cr: ContentResolver?, name: String): Int = throw SettingNotFoundException(name)
        @JvmStatic fun getInt(cr: ContentResolver?, name: String, def: Int): Int = def
    }

    object Secure {
        const val ANDROID_ID = "android_id"

        /** ANDROID_ID — случайный id этой установки Windows-версии (хранится в shared_prefs). */
        @JvmStatic
        fun getString(cr: ContentResolver?, name: String): String? {
            if (name != ANDROID_ID) return null
            val prefs = DesktopSharedPreferences.get("desktop_device")
            prefs.getString("android_id", null)?.let { return it }
            val id = UUID.randomUUID().toString().replace("-", "").take(16)
            prefs.edit().putString("android_id", id).commit()
            return id
        }
    }
}
