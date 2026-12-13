package androidx.core.content

import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.content.pm.PackageManager

/** Windows-версия androidx.core.content.ContextCompat. */
object ContextCompat {
    const val RECEIVER_EXPORTED = 2
    const val RECEIVER_NOT_EXPORTED = 4

    @JvmStatic
    fun checkSelfPermission(context: Context, permission: String): Int = PackageManager.PERMISSION_GRANTED

    @JvmStatic
    fun <T> getSystemService(context: Context, serviceClass: Class<T>): T? = context.getSystemService(serviceClass)

    /** Системных broadcast-ов на Windows нет: приёмник никогда не вызывается. */
    @JvmStatic
    fun registerReceiver(context: Context, receiver: BroadcastReceiver?, filter: IntentFilter, flags: Int): Any? = null
}

inline fun <reified T : Any> Context.getSystemService(): T? = getSystemService(T::class.java)
