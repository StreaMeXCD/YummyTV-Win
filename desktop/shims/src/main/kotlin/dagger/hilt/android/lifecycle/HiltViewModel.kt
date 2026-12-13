package dagger.hilt.android.lifecycle

import kotlin.reflect.KClass

/**
 * Windows-заглушка Hilt. Классы с этой аннотацией попадают в карту ViewModel-ов,
 * которую генерирует задача `generateViewModelBindings` модуля :app.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class HiltViewModel(val assistedFactory: KClass<*> = Any::class)
