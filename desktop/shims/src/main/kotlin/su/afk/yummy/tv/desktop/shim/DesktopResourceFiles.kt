package su.afk.yummy.tv.desktop.shim

import java.io.InputStream

/** Файлы drawable/font из res/ модулей; таблицу id → файл генерирует AndroidResGenerator. */
object DesktopResourceFiles {

    private val table: Map<Int, String> by lazy {
        DesktopResourceFiles::class.java.getResourceAsStream("/yummytv-res/files.tsv")
            ?.bufferedReader(Charsets.UTF_8)
            ?.readLines()
            ?.mapNotNull { line ->
                val (id, file) = line.split('\t').takeIf { it.size == 2 } ?: return@mapNotNull null
                id.toIntOrNull()?.let { it to file }
            }
            ?.toMap()
            .orEmpty()
    }

    fun path(id: Int): String? = table[id]

    fun open(file: String): InputStream? =
        DesktopResourceFiles::class.java.getResourceAsStream("/yummytv-res/files/$file")
}
