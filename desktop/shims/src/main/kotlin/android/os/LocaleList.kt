package android.os

import java.util.Locale

/** Windows-версия android.os.LocaleList. */
class LocaleList(vararg locales: Locale) {
    private val list: List<Locale> = locales.toList().ifEmpty { listOf(Locale.getDefault()) }

    operator fun get(index: Int): Locale = list[index]
    fun size(): Int = list.size
    fun isEmpty(): Boolean = list.isEmpty()
    fun toLanguageTags(): String = list.joinToString(",") { it.toLanguageTag() }

    companion object {
        @JvmStatic fun getDefault(): LocaleList = LocaleList(Locale.getDefault())
        @JvmStatic fun getEmptyLocaleList(): LocaleList = LocaleList()
        @JvmStatic fun forLanguageTags(tags: String?): LocaleList =
            LocaleList(*tags.orEmpty().split(',').filter { it.isNotBlank() }.map { Locale.forLanguageTag(it) }.toTypedArray())
    }
}
