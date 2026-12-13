package dagger.hilt.android

import android.content.Context

/** Windows-заглушка: на Windows нет Activity/Service, аннотация ни на что не влияет. */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class AndroidEntryPoint

/**
 * Доступ к EntryPoint-интерфейсам. Dagger-компонент Windows-приложения реализует их все,
 * поэтому достаточно привести его к нужному типу.
 */
object EntryPointAccessors {
    @JvmStatic
    fun <T> fromApplication(context: Context, entryPoint: Class<T>): T =
        entryPoint.cast(DesktopEntryPoints.component)
}

/** Заполняется при запуске приложения готовым Dagger-компонентом. */
object DesktopEntryPoints {
    @Volatile
    lateinit var component: Any
}
