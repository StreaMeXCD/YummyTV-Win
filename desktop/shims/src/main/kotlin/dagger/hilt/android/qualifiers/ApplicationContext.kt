package dagger.hilt.android.qualifiers

import javax.inject.Qualifier

/** Windows-заглушка Hilt: квалификатор контекста приложения (см. android.content.Context). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
@Target(
    AnnotationTarget.FIELD,
    AnnotationTarget.VALUE_PARAMETER,
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.PROPERTY_SETTER,
)
annotation class ApplicationContext
