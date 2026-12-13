package su.afk.yummy.tv.core.storage.di

import android.content.Context
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import su.afk.yummy.tv.core.storage.db.AppDatabase
import javax.inject.Singleton

/**
 * Windows-версия StorageModule: та же схема Room, но через встроенный SQLite (BundledSQLiteDriver).
 * Миграций Android-версии нет: на Windows база всегда создаётся в актуальной схеме, а при смене
 * схемы кэш пересоздаётся (в нём только кэш ответов API и локальный прогресс).
 */
@Module
@InstallIn(SingletonComponent::class)
object StorageModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder<AppDatabase>(name = context.getDatabasePath("yummy_cache.db").absolutePath)
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
}
