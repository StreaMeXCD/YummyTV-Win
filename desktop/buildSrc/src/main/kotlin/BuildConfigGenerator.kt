import java.io.File

/** Классы `<namespace>.BuildConfig`, которые на Android генерирует AGP. */
object BuildConfigGenerator {

    fun generate(
        modules: List<RepoModules.Module>,
        out: File,
        versionName: String,
        extraFields: Map<String, Map<String, String>>,
    ) {
        out.deleteRecursively()
        modules.mapNotNull { it.namespace }.distinct().forEach { namespace ->
            val fields = linkedMapOf(
                "DEBUG" to "false",
                "BUILD_TYPE" to "\"release\"",
                "VERSION_NAME" to "\"$versionName\"",
                "APPLICATION_ID" to "\"su.afk.yummy.tv.desktop\"",
            )
            extraFields[namespace]?.forEach { (k, v) -> fields[k] = "\"$v\"" }
            val text = buildString {
                appendLine("// Сгенерировано BuildConfigGenerator (Windows-сборка). Не редактировать.")
                appendLine("package $namespace")
                appendLine()
                appendLine("object BuildConfig {")
                fields.forEach { (k, v) -> appendLine("    const val $k = $v") }
                appendLine("}")
            }
            val file = out.resolve(namespace.replace('.', '/')).resolve("BuildConfig.kt")
            file.parentFile.mkdirs()
            file.writeText(text, Charsets.UTF_8)
        }
    }
}
