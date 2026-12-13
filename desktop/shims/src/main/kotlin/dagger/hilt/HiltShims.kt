package dagger.hilt

import kotlin.reflect.KClass

/**
 * Windows-заглушка Hilt: все модули проекта ставятся в SingletonComponent, а на Windows их
 * перечисляет общий Dagger-компонент приложения (см. :app DesktopComponent), поэтому сама
 * аннотация ничего не делает.
 */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class InstallIn(vararg val value: KClass<*>)

/** Интерфейсы с этой аннотацией наследует Dagger-компонент приложения. */
@Target(AnnotationTarget.CLASS)
@Retention(AnnotationRetention.BINARY)
annotation class EntryPoint
