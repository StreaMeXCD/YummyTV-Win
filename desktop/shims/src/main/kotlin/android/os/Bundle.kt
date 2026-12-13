package android.os

/** Windows-заглушка android.os.Bundle: просто словарь. */
class Bundle() {
    private val map = LinkedHashMap<String, Any?>()

    fun put(key: String, value: Any?) { map[key] = value }
    fun putAll(other: Bundle) { map.putAll(other.map) }
    fun get(key: String): Any? = map[key]
    fun containsKey(key: String): Boolean = key in map
    fun keySet(): Set<String> = map.keys
    fun isEmpty(): Boolean = map.isEmpty()

    fun putString(key: String, value: String?) = put(key, value)
    fun putInt(key: String, value: Int) = put(key, value)
    fun putLong(key: String, value: Long) = put(key, value)
    fun putBoolean(key: String, value: Boolean) = put(key, value)
    fun getString(key: String): String? = map[key] as? String
    fun getString(key: String, def: String): String = map[key] as? String ?: def
    fun getInt(key: String, def: Int = 0): Int = map[key] as? Int ?: def
    fun getLong(key: String, def: Long = 0): Long = map[key] as? Long ?: def
    fun getBoolean(key: String, def: Boolean = false): Boolean = map[key] as? Boolean ?: def
}
