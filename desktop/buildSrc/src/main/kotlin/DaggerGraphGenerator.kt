import java.io.File

/**
 * Замена Hilt-агрегации для Windows-сборки: находит в исходниках все модули с
 * `@InstallIn(SingletonComponent::class)` и все `@HiltViewModel` и пишет обычный Dagger-компонент
 * `su.afk.yummy.tv.desktop.di.DesktopComponent` с картами ViewModel-ов и assisted-фабрик.
 */
object DaggerGraphGenerator {

    private val packageRegex = Regex("""^package\s+([\w.]+)""", RegexOption.MULTILINE)
    private val entryPointRegex = Regex("""@EntryPoint\b""")
    private val installInRegex = Regex("""@InstallIn\(\s*SingletonComponent::class\s*\)""")
    private val declarationRegex = Regex("""\b(?:class|object|interface)\s+(\w+)""")
    private val viewModelRegex = Regex("""@HiltViewModel(?:\(\s*assistedFactory\s*=\s*([\w.]+)::class\s*\))?""")

    fun generate(sourceRoots: List<File>, out: File) {
        val modules = sortedSetOf<String>()
        val viewModels = sortedSetOf<String>()
        val factories = sortedSetOf<String>()
        val entryPoints = sortedSetOf<String>()
        sourceRoots.filter { it.isDirectory }.forEach { root ->
            root.walkTopDown().filter { it.isFile && it.extension == "kt" }.forEach { file ->
                val text = file.readText()
                if (!text.contains("@InstallIn") && !text.contains("@HiltViewModel") && !text.contains("@EntryPoint")) return@forEach
                val pkg = packageRegex.find(text)?.groupValues?.get(1) ?: return@forEach
                entryPointRegex.findAll(text).forEach { match ->
                    val name = declarationRegex.find(text, match.range.last)?.groupValues?.get(1) ?: return@forEach
                    entryPoints += "$pkg.$name"
                }
                installInRegex.findAll(text).forEach { match ->
                    val name = declarationRegex.find(text, match.range.last)?.groupValues?.get(1) ?: return@forEach
                    modules += "$pkg.$name"
                }
                viewModelRegex.findAll(text).forEach { match ->
                    val name = declarationRegex.find(text, match.range.last)?.groupValues?.get(1) ?: return@forEach
                    val factory = match.groupValues[1]
                    if (factory.isEmpty()) {
                        viewModels += "$pkg.$name"
                    } else {
                        factories += if (factory.startsWith("$name.") || !factory.contains('.')) "$pkg.$factory" else factory
                    }
                }
            }
        }

        modules.removeAll(entryPoints)

        val sb = StringBuilder()
        sb.appendLine("// Сгенерировано DaggerGraphGenerator (desktop/buildSrc). Не редактировать.")
        sb.appendLine("// Based on YummyTV — https://github.com/Helandy/YummyTV")
        sb.appendLine("package su.afk.yummy.tv.desktop.di")
        sb.appendLine()
        sb.appendLine("import android.content.Context")
        sb.appendLine("import androidx.lifecycle.ViewModel")
        sb.appendLine("import dagger.BindsInstance")
        sb.appendLine("import dagger.Component")
        sb.appendLine("import dagger.hilt.android.qualifiers.ApplicationContext")
        sb.appendLine("import javax.inject.Provider")
        sb.appendLine("import javax.inject.Singleton")
        sb.appendLine()
        sb.appendLine("@Singleton")
        sb.appendLine("@Component(")
        sb.appendLine("    modules = [")
        (modules + "su.afk.yummy.tv.desktop.di.DesktopViewModelsModule").forEach { sb.appendLine("        $it::class,") }
        sb.appendLine("    ],")
        sb.appendLine(")")
        sb.appendLine("interface DesktopComponent : " + (listOf("DesktopAppEntryPoint") + entryPoints).joinToString(", ") + " {")
        sb.appendLine("    fun viewModelProviders(): Map<Class<*>, @JvmSuppressWildcards Provider<ViewModel>>")
        sb.appendLine("    fun assistedFactories(): Map<Class<*>, @JvmSuppressWildcards Provider<Any>>")
        sb.appendLine()
        sb.appendLine("    @Component.Factory")
        sb.appendLine("    interface Factory {")
        sb.appendLine("        fun create(@BindsInstance @ApplicationContext context: Context): DesktopComponent")
        sb.appendLine("    }")
        sb.appendLine("}")
        sb.appendLine()
        sb.appendLine("@dagger.Module")
        sb.appendLine("internal abstract class DesktopViewModelsModule {")
        viewModels.forEachIndexed { i, vm ->
            sb.appendLine("    @dagger.Binds @dagger.multibindings.IntoMap @dagger.multibindings.ClassKey($vm::class)")
            sb.appendLine("    abstract fun viewModel$i(vm: $vm): ViewModel")
        }
        sb.appendLine()
        sb.appendLine("    companion object {")
        factories.forEachIndexed { i, factory ->
            sb.appendLine("        @dagger.Provides @dagger.multibindings.IntoMap @dagger.multibindings.ClassKey($factory::class)")
            sb.appendLine("        fun factory$i(factory: $factory): Any = factory")
        }
        sb.appendLine("    }")
        sb.appendLine("}")

        val target = out.resolve("su/afk/yummy/tv/desktop/di/DesktopComponent.kt")
        target.parentFile.mkdirs()
        val content = sb.toString()
        if (!target.isFile || target.readText() != content) target.writeText(content)
    }
}
