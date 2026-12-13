package androidx.datastore.preferences

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import okio.Path.Companion.toOkioPath
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

/**
 * Windows-версия делегата `preferencesDataStore` (на Android он берёт путь из Context).
 * Файл — `%APPDATA%\YummyTV\files\datastore\<name>.preferences_pb`, как на Android.
 */
fun preferencesDataStore(
    name: String,
    corruptionHandler: ReplaceFileCorruptionHandler<Preferences>? = null,
    produceMigrations: (Context) -> List<DataMigration<Preferences>> = { listOf() },
    scope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
): ReadOnlyProperty<Context, DataStore<Preferences>> = object : ReadOnlyProperty<Context, DataStore<Preferences>> {
    @Volatile
    private var instance: DataStore<Preferences>? = null

    override fun getValue(thisRef: Context, property: KProperty<*>): DataStore<Preferences> =
        instance ?: synchronized(this) {
            instance ?: PreferenceDataStoreFactory.createWithPath(
                corruptionHandler = corruptionHandler,
                migrations = produceMigrations(thisRef),
                scope = scope,
                produceFile = {
                    thisRef.filesDir.resolve("datastore").apply { mkdirs() }
                        .resolve("$name.preferences_pb").toOkioPath()
                },
            ).also { instance = it }
        }
}
