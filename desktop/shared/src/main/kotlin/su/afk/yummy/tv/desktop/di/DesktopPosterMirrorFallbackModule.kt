package su.afk.yummy.tv.desktop.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import su.afk.yummy.tv.core.model.anime.utils.PosterMirrorFallbackInitializer

/** Набор запасных источников постеров может быть пустым (на Android — PosterMirrorFallbackModule из :app). */
@Module
@InstallIn(SingletonComponent::class)
interface DesktopPosterMirrorFallbackModule {
    @Multibinds
    fun bindPosterMirrorFallbackInitializers(): Set<PosterMirrorFallbackInitializer>
}
