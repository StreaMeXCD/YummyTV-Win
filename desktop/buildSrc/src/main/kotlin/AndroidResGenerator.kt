import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Превращает Android-ресурсы модулей в то, что понимает Windows-сборка:
 *
 * - классы `<namespace>.R` с целочисленными id (`R.string.x`, `R.plurals.x`, `R.drawable.x`, `R.font.x`),
 *   чтобы исходники с `stringResource(R.string.x)` компилировались без изменений;
 * - таблицы `yummytv-res/strings-<lang>.tsv` (default/ru/uk), которые читает DesktopStrings;
 * - копии drawable/font-файлов `yummytv-res/files/<id>.<ext>` и таблицу `yummytv-res/files.tsv`.
 */
object AndroidResGenerator {

    private const val FIRST_ID = 0x7f000001

    private val languages = mapOf("values" to "default", "values-ru" to "ru", "values-uk" to "uk")

    /**
     * @param overridesDir `desktop/res-overrides`: `values`, `values-ru`, `values-uk` — строки с тем же именем строки, что и в модулях,
     * заменяют её текст в Windows-сборке (например, подписи без упоминания телефонных функций).
     */
    fun generate(modules: List<RepoModules.Module>, kotlinOut: File, resOut: File, overridesDir: File? = null) {
        kotlinOut.deleteRecursively()
        resOut.deleteRecursively()
        val overrides: Map<String, Map<String, String>> = languages.keys.associateWith { dirName ->
            overridesDir?.resolve(dirName)?.listFiles { f -> f.extension == "xml" }.orEmpty()
                .flatMap { parseValues(it) }.filter { it.type == "string" }.associate { it.name to it.value }
        }
        val filesOut = resOut.resolve("yummytv-res/files").apply { mkdirs() }

        var nextId = FIRST_ID
        val stringRows = languages.values.associateWith { StringBuilder() }
        val fileRows = StringBuilder()

        modules.filter { it.namespace != null }.forEach { module ->
            val res = module.resDir
            // тип ресурса -> имя -> id
            val ids = sortedMapOf<String, MutableMap<String, Int>>()
            fun idOf(type: String, name: String): Int =
                ids.getOrPut(type) { sortedMapOf() }.getOrPut(name) { nextId++ }

            if (res.isDirectory) {
                // Сначала values/ — чтобы id не зависели от порядка переводов.
                val valueDirs = languages.keys.map { res.resolve(it) }.filter { it.isDirectory }
                valueDirs.forEach { dir ->
                    val lang = languages.getValue(dir.name)
                    dir.listFiles { f -> f.extension == "xml" }.orEmpty().sortedBy { it.name }.forEach { xml ->
                        parseValues(xml).forEach { item ->
                            val id = idOf(item.type, item.name)
                            val row = stringRows.getValue(lang)
                            when (item.type) {
                                "string" -> {
                                    val value = overrides[dir.name]?.get(item.name) ?: item.value
                                    row.append(id).append("\ts\t\t").append(escape(value)).append('\n')
                                }
                                "plurals" -> row.append(id).append("\tp\t").append(item.quantity)
                                    .append('\t').append(escape(item.value)).append('\n')
                            }
                        }
                    }
                }
                res.listFiles { f -> f.isDirectory && (f.name.startsWith("drawable") || f.name == "font") }
                    .orEmpty().sortedBy { it.name }
                    .forEach { dir ->
                        val type = if (dir.name == "font") "font" else "drawable"
                        dir.listFiles().orEmpty().sortedBy { it.name }.forEach { file ->
                            val name = file.nameWithoutExtension
                            val known = ids[type]?.containsKey(name) == true
                            val id = idOf(type, name)
                            if (!known) {
                                file.copyTo(filesOut.resolve("$id.${file.extension}"), overwrite = true)
                                fileRows.append(id).append('\t').append("$id.${file.extension}").append('\n')
                            }
                        }
                    }
            }
            writeR(kotlinOut, module.namespace!!, ids)
        }

        stringRows.forEach { (lang, rows) ->
            resOut.resolve("yummytv-res/strings-$lang.tsv").writeText(rows.toString(), Charsets.UTF_8)
        }
        resOut.resolve("yummytv-res/files.tsv").writeText(fileRows.toString(), Charsets.UTF_8)
    }

    private fun writeR(kotlinOut: File, namespace: String, ids: Map<String, Map<String, Int>>) {
        val text = buildString {
            appendLine("// Сгенерировано AndroidResGenerator (Windows-сборка). Не редактировать.")
            appendLine("package $namespace")
            appendLine()
            appendLine("@Suppress(\"ClassName\", \"ObjectPropertyName\", \"unused\")")
            appendLine("object R {")
            ids.forEach { (type, names) ->
                appendLine("    object $type {")
                names.forEach { (name, id) -> appendLine("        const val `${name.replace('.', '_')}`: Int = $id") }
                appendLine("    }")
            }
            appendLine("}")
        }
        val file = kotlinOut.resolve(namespace.replace('.', '/')).resolve("R.kt")
        file.parentFile.mkdirs()
        file.writeText(text, Charsets.UTF_8)
    }

    private data class ValueItem(val type: String, val name: String, val quantity: String, val value: String)

    private fun parseValues(xml: File): List<ValueItem> {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = false }
        val doc = factory.newDocumentBuilder().parse(xml)
        val result = mutableListOf<ValueItem>()
        val children = doc.documentElement.childNodes
        for (i in 0 until children.length) {
            val el = children.item(i) as? Element ?: continue
            val name = el.getAttribute("name").takeIf { it.isNotEmpty() } ?: continue
            when (el.tagName) {
                "string" -> result += ValueItem("string", name, "", androidText(el))
                "plurals" -> {
                    val items = el.getElementsByTagName("item")
                    for (j in 0 until items.length) {
                        val item = items.item(j) as Element
                        result += ValueItem("plurals", name, item.getAttribute("quantity"), androidText(item))
                    }
                }
            }
        }
        return result
    }

    /** Текст строки с правилами aapt: \n, \', \", @string-ссылки не используются в проекте. */
    private fun androidText(el: Element): String {
        val raw = buildString { appendText(el) }
        var text = raw
        val quoted = text.length >= 2 && text.startsWith('"') && text.endsWith('"')
        if (quoted) text = text.substring(1, text.length - 1) else text = text.replace(Regex("""\s+"""), " ").trim()
        val out = StringBuilder()
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c == '\\' && i + 1 < text.length) {
                when (val n = text[i + 1]) {
                    'n' -> out.append('\n')
                    't' -> out.append('\t')
                    'u' -> if (i + 5 < text.length) {
                        out.append(text.substring(i + 2, i + 6).toInt(16).toChar()); i += 4
                    }
                    else -> out.append(n)
                }
                i += 2
            } else if (c == '"' && !quoted) {
                i++
            } else {
                out.append(c); i++
            }
        }
        return out.toString()
    }

    private fun StringBuilder.appendText(node: Node) {
        val children = node.childNodes
        for (i in 0 until children.length) {
            val child = children.item(i)
            when (child.nodeType) {
                Node.TEXT_NODE, Node.CDATA_SECTION_NODE -> append(child.nodeValue)
                Node.ELEMENT_NODE -> appendText(child) // <xliff:g>, <b> и т.п. — берём текст
            }
        }
    }

    private fun escape(value: String): String =
        value.replace("\\", "\\\\").replace("\n", "\\n").replace("\t", "\\t")
}
