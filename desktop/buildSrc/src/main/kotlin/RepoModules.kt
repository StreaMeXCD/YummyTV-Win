import java.io.File

/**
 * Модули основного (Android) репозитория, исходники которых компилируются в Windows-сборку.
 *
 * Модули не копируются: srcDirs указывают прямо в `core/`, `feature/`, `source/`, `external/`,
 * поэтому Windows-версия получает изменения основного кода автоматически.
 *
 * - [sharedModules] — без Compose (domain, data, сеть, хранилище) → модуль `:shared`.
 * - [uiModules] — Compose (дизайн-система, presentation, мобильный UI) → модуль `:app`.
 *
 * Отдельные файлы с Android-API исключаются списком `desktop/excluded-sources.txt`;
 * их Windows-замены лежат в `desktop/<модуль>/src/main/kotlin` в том же пакете.
 */
object RepoModules {

    /** Модули, которые на Windows не нужны вовсе: TV-интерфейс, Android-приложение, тесты. */
    private val skipped = listOf(
        Regex("""^app$"""),
        Regex("""^baselineprofile$"""),
        Regex("""^core/testing$"""),
        Regex("""^core/tv$"""),
        Regex(""".*/ui-tv$"""),
        Regex("""^feature/catalog/android$"""),
    )

    fun repoRoot(desktopRoot: File): File = desktopRoot.parentFile

    private fun allModules(repo: File): List<Module> =
        listOf("core", "feature", "source", "external")
            .map { repo.resolve(it) }
            .flatMap { top -> top.walkTopDown().filter { it.name == "build.gradle.kts" }.toList() }
            .map { buildFile ->
                val dir = buildFile.parentFile
                val path = dir.relativeTo(repo).invariantSeparatorsPath
                val text = buildFile.readText()
                Module(
                    path = path,
                    dir = dir,
                    isCompose = "compose" in text.lowercase().substringBefore("dependencies"),
                    namespace = Regex("""namespace\s*=\s*"([^"]+)"""").find(text)?.groupValues?.get(1),
                )
            }
            .filter { m -> skipped.none { it.matches(m.path) } }
            .sortedBy { it.path }

    fun sharedModules(repo: File): List<Module> = allModules(repo).filter { !it.isCompose }

    fun uiModules(repo: File): List<Module> = allModules(repo).filter { it.isCompose }

    /** Пути (относительно корня репозитория) исходников, вместо которых используются Windows-версии. */
    fun excludedSources(desktopRoot: File): Set<String> =
        desktopRoot.resolve("excluded-sources.txt")
            .takeIf { it.isFile }
            ?.readLines()
            ?.map { it.substringBefore('#').trim().replace('\\', '/') }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            .orEmpty()

    data class Module(
        val path: String,
        val dir: File,
        val isCompose: Boolean,
        val namespace: String?,
    ) {
        val kotlinDirs: List<File>
            get() = listOf("src/main/kotlin", "src/main/java").map { dir.resolve(it) }.filter { it.isDirectory }

        val resDir: File get() = dir.resolve("src/main/res")
    }
}
