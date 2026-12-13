package dagger.hilt.android.scopes

/**
 * Windows-заглушка Hilt. Намеренно НЕ @Scope: у Windows-приложения один компонент, и такие
 * зависимости просто создаются заново для каждого ViewModel — как и при Hilt-скоупе ViewModel.
 */
@Retention(AnnotationRetention.BINARY)
annotation class ViewModelScoped
