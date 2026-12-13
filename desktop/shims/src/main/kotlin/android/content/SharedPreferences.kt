package android.content

import java.io.File
import java.util.Properties
import java.util.concurrent.ConcurrentHashMap

/** Windows-версия android.content.SharedPreferences: файл `.properties` в каталоге данных. */
interface SharedPreferences {
    fun getString(key: String, defValue: String?): String?
    fun getStringSet(key: String, defValues: Set<String>?): Set<String>?
    fun getInt(key: String, defValue: Int): Int
    fun getLong(key: String, defValue: Long): Long
    fun getFloat(key: String, defValue: Float): Float
    fun getBoolean(key: String, defValue: Boolean): Boolean
    fun contains(key: String): Boolean
    val all: Map<String, *>
    fun edit(): Editor
    fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener)
    fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener)

    fun interface OnSharedPreferenceChangeListener {
        fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences, key: String?)
    }

    interface Editor {
        fun putString(key: String, value: String?): Editor
        fun putStringSet(key: String, values: Set<String>?): Editor
        fun putInt(key: String, value: Int): Editor
        fun putLong(key: String, value: Long): Editor
        fun putFloat(key: String, value: Float): Editor
        fun putBoolean(key: String, value: Boolean): Editor
        fun remove(key: String): Editor
        fun clear(): Editor
        fun commit(): Boolean
        fun apply()
    }
}

internal class FileSharedPreferences(private val file: File) : SharedPreferences {
    private val props = Properties().apply { if (file.isFile) file.reader(Charsets.UTF_8).use { load(it) } }

    private fun raw(key: String): String? = synchronized(props) { props.getProperty(key) }

    override fun getString(key: String, defValue: String?): String? = raw("s.$key") ?: defValue
    override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? =
        raw("set.$key")?.let { v -> if (v.isEmpty()) emptySet() else v.split('\u0001').toSet() } ?: defValues
    override fun getInt(key: String, defValue: Int): Int = raw("i.$key")?.toIntOrNull() ?: defValue
    override fun getLong(key: String, defValue: Long): Long = raw("l.$key")?.toLongOrNull() ?: defValue
    override fun getFloat(key: String, defValue: Float): Float = raw("f.$key")?.toFloatOrNull() ?: defValue
    override fun getBoolean(key: String, defValue: Boolean): Boolean = raw("b.$key")?.toBooleanStrictOrNull() ?: defValue
    override fun contains(key: String): Boolean = synchronized(props) {
        props.stringPropertyNames().any { it.substringAfter('.') == key }
    }
    override val all: Map<String, *>
        get() = synchronized(props) { props.stringPropertyNames().associate { it.substringAfter('.') to props.getProperty(it) } }

    override fun edit(): SharedPreferences.Editor = EditorImpl()

    private val listeners = java.util.concurrent.CopyOnWriteArraySet<SharedPreferences.OnSharedPreferenceChangeListener>()

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        listeners += listener
    }

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        listeners -= listener
    }

    private fun notifyChanged(keys: Collection<String>) {
        keys.forEach { key -> listeners.forEach { it.onSharedPreferenceChanged(this, key) } }
    }

    private inner class EditorImpl : SharedPreferences.Editor {
        private val changes = LinkedHashMap<String, String?>()
        private val removed = LinkedHashSet<String>()
        private var clear = false

        private fun put(prefix: String, key: String, value: String?) = apply {
            removed += key
            if (value != null) changes["$prefix.$key"] = value
        }

        override fun putString(key: String, value: String?) = put("s", key, value)
        override fun putStringSet(key: String, values: Set<String>?) = put("set", key, values?.joinToString("\u0001"))
        override fun putInt(key: String, value: Int) = put("i", key, value.toString())
        override fun putLong(key: String, value: Long) = put("l", key, value.toString())
        override fun putFloat(key: String, value: Float) = put("f", key, value.toString())
        override fun putBoolean(key: String, value: Boolean) = put("b", key, value.toString())
        override fun remove(key: String) = apply { removed += key }
        override fun clear() = apply { clear = true }

        override fun commit(): Boolean {
            synchronized(props) {
                if (clear) props.clear()
                props.stringPropertyNames().filter { it.substringAfter('.') in removed }.forEach { props.remove(it) }
                changes.forEach { (k, v) -> props.setProperty(k, v) }
                file.parentFile.mkdirs()
                file.writer(Charsets.UTF_8).use { props.store(it, null) }
            }
            notifyChanged(removed)
            return true
        }

        override fun apply() {
            commit()
        }
    }
}

internal object DesktopSharedPreferences {
    private val cache = ConcurrentHashMap<String, SharedPreferences>()

    fun get(name: String): SharedPreferences = cache.getOrPut(name) {
        FileSharedPreferences(DesktopAppInfo.dataDir.resolve("shared_prefs").resolve("$name.properties"))
    }
}
