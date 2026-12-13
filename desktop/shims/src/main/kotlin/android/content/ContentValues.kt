package android.content

/** Windows-версия ContentValues: словарь значений для ContentResolver.insert/update. */
class ContentValues() {
    private val values = LinkedHashMap<String, Any?>()

    fun put(key: String, value: String?) { values[key] = value }
    fun put(key: String, value: Int?) { values[key] = value }
    fun put(key: String, value: Long?) { values[key] = value }
    fun put(key: String, value: Boolean?) { values[key] = value }
    fun put(key: String, value: Double?) { values[key] = value }
    fun putNull(key: String) { values[key] = null }
    fun getAsString(key: String): String? = values[key]?.toString()
    fun get(key: String): Any? = values[key]
    fun clear() = values.clear()
    fun containsKey(key: String): Boolean = key in values
    fun size(): Int = values.size
}
