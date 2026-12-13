package su.afk.yummy.tv.desktop.shim

import java.util.Locale

/**
 * Строки Android-ресурсов для Windows-сборки.
 *
 * Задача `generateAndroidResources` модуля :shared превращает `strings.xml` из `res/values`, `values-ru`, `values-uk` всех
 * модулей в классы `R` (целые id, как на Android) и таблицу `/yummytv-res/strings-<lang>.tsv`.
 * Здесь таблица читается по id. Язык — как на Android: ru/uk по системной локали, иначе values/.
 */
object DesktopStrings {

    @Volatile
    var languageOverride: String? = null

    private val language: String
        get() = languageOverride ?: when (Locale.getDefault().language) {
            "ru", "be", "kk" -> "ru"
            "uk" -> "uk"
            else -> "default"
        }

    private class Table(val strings: Map<Int, String>, val plurals: Map<Int, Map<String, String>>)

    private val tables = HashMap<String, Table>()

    private fun table(lang: String): Table = synchronized(tables) {
        tables.getOrPut(lang) { load(lang) }
    }

    private fun load(lang: String): Table {
        val strings = HashMap<Int, String>()
        val plurals = HashMap<Int, MutableMap<String, String>>()
        val stream = DesktopStrings::class.java.getResourceAsStream("/yummytv-res/strings-$lang.tsv")
            ?: return Table(emptyMap(), emptyMap())
        stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.forEach { line ->
                val parts = line.split('\t', limit = 4)
                if (parts.size < 4) return@forEach
                val id = parts[0].toIntOrNull() ?: return@forEach
                val value = unescape(parts[3])
                when (parts[1]) {
                    "s" -> strings[id] = value
                    "p" -> plurals.getOrPut(id) { HashMap() }[parts[2]] = value
                }
            }
        }
        return Table(strings, plurals)
    }

    private fun unescape(raw: String): String =
        raw.replace("\\t", "\t").replace("\\n", "\n").replace("\\\\", "\\")

    /** Строки фреймворка (android.R.string). */
    private val framework = mapOf(
        0x01040000 to mapOf("default" to "Cancel", "ru" to "Отмена", "uk" to "Скасувати"),
        0x0104000a to mapOf("default" to "OK", "ru" to "ОК", "uk" to "OK"),
    )

    fun get(id: Int): String =
        framework[id]?.let { it[language] ?: it.getValue("default") }
            ?: table(language).strings[id] ?: table("default").strings[id] ?: "#$id"

    fun format(id: Int, vararg args: Any?): String = formatSafe(get(id), args)

    fun plural(id: Int, quantity: Int): String {
        val forms = table(language).plurals[id] ?: table("default").plurals[id] ?: return "#$id"
        val category = pluralCategory(language, quantity)
        return forms[category] ?: forms["other"] ?: forms.values.first()
    }

    fun plural(id: Int, quantity: Int, vararg args: Any?): String = formatSafe(plural(id, quantity), args)

    private fun formatSafe(pattern: String, args: Array<out Any?>): String =
        if (args.isEmpty()) pattern else runCatching { String.format(pattern, *args) }.getOrDefault(pattern)

    /** Правила CLDR для языков приложения (en, ru, uk). */
    private fun pluralCategory(lang: String, n: Int): String {
        if (lang == "default") return if (n == 1) "one" else "other"
        val mod10 = n % 10
        val mod100 = n % 100
        return when {
            mod10 == 1 && mod100 != 11 -> "one"
            mod10 in 2..4 && mod100 !in 12..14 -> "few"
            else -> "many"
        }
    }
}
