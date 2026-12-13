import java.io.File

/**
 * Точечные правки исходников основного репозитория для Windows-сборки.
 *
 * Каждый файл с расширением `.patch` в `desktop/patches` описывает правки одного или нескольких исходников:
 *
 * ```
 * file: core/designsystem/src/main/kotlin/.../X.kt
 * <<<
 * текст, который нужно найти (ровно одно вхождение)
 * ===
 * текст замены
 * >>>
 * ```
 *
 * Пропатченная копия кладётся в build/generated, оригинал исключается из компиляции.
 * Если искомый текст не найден (оригинал поменялся), сборка падает с понятной ошибкой —
 * так правки не «отваливаются» молча после обновления основного кода.
 */
object SourcePatches {

    data class Edit(val find: String, val replace: String)

    fun parse(desktopRoot: File): Map<String, List<Edit>> {
        val result = linkedMapOf<String, MutableList<Edit>>()
        val dir = desktopRoot.resolve("patches")
        dir.listFiles { f -> f.extension == "patch" }.orEmpty().sortedBy { it.name }.forEach { patchFile ->
            var current: String? = null
            val lines = patchFile.readLines(Charsets.UTF_8)
            var i = 0
            while (i < lines.size) {
                val line = lines[i]
                when {
                    line.startsWith("file:") -> current = line.removePrefix("file:").trim().replace('\\', '/')
                    line == "<<<" -> {
                        val file = current ?: error("${patchFile.name}:${i + 1}: правка до строки file:")
                        val find = StringBuilder()
                        val replace = StringBuilder()
                        var target = find
                        i++
                        while (i < lines.size && lines[i] != ">>>") {
                            if (lines[i] == "===") target = replace
                            else target.append(lines[i]).append('\n')
                            i++
                        }
                        result.getOrPut(file) { mutableListOf() } +=
                            Edit(find.toString().removeSuffix("\n"), replace.toString().removeSuffix("\n"))
                    }
                }
                i++
            }
        }
        return result
    }

    /** @return относительные пути пропатченных файлов (их оригиналы нужно исключить). */
    fun apply(repo: File, desktopRoot: File, out: File): Set<String> {
        out.deleteRecursively()
        val patches = parse(desktopRoot)
        patches.forEach { (path, edits) ->
            val source = repo.resolve(path)
            require(source.isFile) { "Патч для несуществующего файла: $path" }
            var text = source.readText(Charsets.UTF_8).replace("\r\n", "\n")
            edits.forEach { edit ->
                val index = text.indexOf(edit.find)
                require(index >= 0) { "Патч не применяется к $path: не найден фрагмент\n${edit.find}" }
                require(text.indexOf(edit.find, index + 1) < 0) { "Патч для $path: фрагмент найден больше одного раза\n${edit.find}" }
                text = text.replaceRange(index, index + edit.find.length, edit.replace)
            }
            val target = out.resolve(path.substringAfter("/src/main/kotlin/").substringAfter("/src/main/java/"))
            target.parentFile.mkdirs()
            target.writeText("// Windows-сборка: пропатченная копия $path (см. desktop/patches)\n$text", Charsets.UTF_8)
        }
        return patches.keys
    }
}
