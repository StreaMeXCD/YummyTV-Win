// Все исходники основного репозитория (core, feature, source, external), кроме TV-интерфейса
// и Android-приложения, компилируются здесь одним модулем. Список модулей — buildSrc/RepoModules.kt,
// исключённые файлы — ../excluded-sources.txt, их Windows-замены — src/main/kotlin этого модуля.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.ksp)
}

val repo = RepoModules.repoRoot(rootDir)
val modules = RepoModules.sharedModules(repo) + RepoModules.uiModules(repo)
val patched = SourcePatches.parse(rootDir).keys
val excluded = RepoModules.excludedSources(rootDir) + patched
val generatedPatched = layout.buildDirectory.dir("generated/patched/kotlin")

val applySourcePatches by tasks.registering {
    description = "Точечные правки исходников (desktop/patches/*.patch)"
    inputs.dir(rootDir.resolve("patches")).optional()
    inputs.files(patched.map { repo.resolve(it) })
    outputs.dir(generatedPatched)
    doLast { SourcePatches.apply(repo, rootDir, generatedPatched.get().asFile) }
}
val versionName = providers.gradleProperty("yummytv.versionName").get()

val generatedR = layout.buildDirectory.dir("generated/androidRes/kotlin")
val generatedRes = layout.buildDirectory.dir("generated/androidRes/resources")
val generatedBuildConfig = layout.buildDirectory.dir("generated/buildConfig/kotlin")

val generateAndroidResources by tasks.registering {
    description = "R-классы и таблицы строк из res/ модулей основного репозитория"
    inputs.files(modules.map { it.resDir }.filter { it.isDirectory })
    inputs.dir(rootDir.resolve("res-overrides")).optional()
    outputs.dirs(generatedR, generatedRes)
    doLast {
        AndroidResGenerator.generate(
            modules, generatedR.get().asFile, generatedRes.get().asFile, rootDir.resolve("res-overrides"),
        )
    }
}

val generateBuildConfig by tasks.registering {
    description = "BuildConfig для каждого namespace"
    inputs.property("versionName", versionName)
    outputs.dir(generatedBuildConfig)
    doLast {
        BuildConfigGenerator.generate(
            modules = modules,
            out = generatedBuildConfig.get().asFile,
            versionName = versionName,
            extraFields = mapOf(
                // Тот же адрес-заглушка, что и в Android-сборке без local.properties: собственный сервер
                // автора приложения не публичен, функции, которые от него зависят, на Windows не работают.
                "su.afk.yummy.tv.core.network" to mapOf(
                    "STATIC_HOST" to "static.self.made",
                    "YUMMY_TV_API_BASE_URL" to "https://api.self.made/api",
                ),
                // S3/CDN-зеркало автора задаётся секретами сборки; без них модуль выключен, как в
                // Android-сборке без local.properties.
                "su.afk.yummy.tv.external.s3mirror" to mapOf(
                    "S3_MIRROR_BASE_URL" to "",
                    "S3_MIRROR_HEADER_NAME" to "",
                    "S3_MIRROR_TOKEN" to "",
                    "S3_POSTERS_FIRST" to "false",
                    "S3_STILLS_FIRST" to "false",
                ),
            ),
        )
    }
}

// Отфильтрованная копия исходников репозитория (пути внутри — как в репозитории). Фильтр
// sourceSet.exclude до KSP2 не доходит: он читает каталоги целиком, поэтому копируем.
val repoSources = layout.buildDirectory.dir("generated/repo-src")
val lazyRowCall = Regex("""(?<![\w.])LazyRow\(""")
val collectRepoSources by tasks.registering(Sync::class) {
    description = "Исходники модулей репозитория без исключённых файлов"
    into(repoSources)
    // Из Android-модуля :app берём только платформенно-независимую логику.
    from(repo.resolve("app/src/main/kotlin")) {
        include("su/afk/yummy/tv/android/outbox/PendingMutationFlushRunner.kt")
        include("su/afk/yummy/tv/android/startup/WatchedEpisodeRuleSync.kt")
        include("su/afk/yummy/tv/android/image/YaniStaticHostMapper.kt")
        include("su/afk/yummy/tv/android/image/StaticAssetCacheStrategy.kt")
        into("app/src/main/kotlin")
    }
    modules.flatMap { it.kotlinDirs }.filter { it.isDirectory }.forEach { dir ->
        val dirRel = dir.relativeTo(repo).invariantSeparatorsPath
        from(dir) {
            into(dirRel)
            // Горизонтальные ряды листаются мышью: каждый LazyRow( заменяется на DesktopLazyRow
            // (та же сигнатура, см. shared/src/main/kotlin/.../desktop/compose/DesktopLazyRow.kt).
            filteringCharset = "UTF-8"
            filter { line -> lazyRowCall.replace(line, "su.afk.yummy.tv.desktop.compose.DesktopLazyRow(") }
            exclude { element ->
                if (element.isDirectory) return@exclude false
                val rel = "$dirRel/${element.relativePath.pathString}"
                rel in excluded || excluded.any { it.endsWith("/") && rel.startsWith(it) }
            }
        }
    }
}

// Вместо Hilt: Dagger-компонент со всеми @InstallIn-модулями и картой @HiltViewModel.
val generatedDi = layout.buildDirectory.dir("generated/desktopDi/kotlin")
val generateDesktopComponent by tasks.registering {
    description = "DesktopComponent (Dagger) из @InstallIn-модулей и @HiltViewModel"
    dependsOn(collectRepoSources, applySourcePatches)
    val roots = listOf(repoSources.get().asFile, generatedPatched.get().asFile, projectDir.resolve("src/main/kotlin"))
    inputs.files(roots)
    outputs.dir(generatedDi)
    doLast { DaggerGraphGenerator.generate(roots, generatedDi.get().asFile) }
}

sourceSets.main {
    kotlin.srcDir(generatedDi)
    kotlin.srcDir(repoSources)
    kotlin.srcDir(generatedR)
    kotlin.srcDir(generatedBuildConfig)
    kotlin.srcDir(generatedPatched)
    resources.srcDir(generatedRes)
}

val generators = listOf(collectRepoSources, generateDesktopComponent, generateAndroidResources, generateBuildConfig, applySourcePatches)
tasks.named("compileKotlin") { dependsOn(generators) }
tasks.matching { it.name.startsWith("ksp") }.configureEach { dependsOn(generators) }
tasks.named("processResources") { dependsOn(generateAndroidResources) }

ksp {
    arg("room.generateKotlin", "true")
    arg("dagger.fastInit", "enabled")
}

dependencies {
    api(project(":shims"))
    api(project(":media3-vlc"))

    // Compose Multiplatform (Windows)
    api(desk.compose.runtime)
    api(desk.compose.foundation)
    api(desk.compose.ui)
    api(desk.compose.ui.tooling.preview)
    api(desk.compose.material3)
    api(desk.compose.icons.core)
    api(desk.compose.icons.extended)
    api(desk.compose.adaptive)
    api(desk.compose.adaptive.layout)
    api(desk.compose.adaptive.navigation)
    api(desk.compose.adaptive.navigation3)
    api(desk.compose.navigation.suite)
    api(desk.lifecycle.viewmodel.compose)
    api(desk.lifecycle.runtime.compose)
    api(desk.lifecycle.viewmodel.navigation3)
    api(desk.navigation3.ui)

    // Общие с Android библиотеки (KMP/JVM)
    api(libs.kotlinx.coroutines.core)
    api(libs.kotlinx.serialization.json)
    api(libs.kotlinx.collections.immutable)
    api(libs.ktor.client.core)
    api(libs.ktor.client.okhttp)
    api(libs.ktor.client.cio)
    api(libs.ktor.client.logging)
    api(libs.ktor.client.contentNegotiation)
    api(libs.ktor.serialization.kotlinxJson)
    api(libs.ktor.client.encoding)
    api(libs.ktor.server.core)
    api(libs.ktor.server.cio)
    api(libs.ktor.server.contentNegotiation)
    api(libs.okhttp)
    api(libs.okhttp.dnsoverhttps)
    api(libs.coil.core)
    api(libs.coil.compose)
    api(libs.coil.network.ktor3)
    api(libs.jsoup)
    api(libs.zxing.core)
    api(desk.jna.platform) // DPAPI Windows для токенов входа
    api(desk.jmdns) // вход с телефона по локальной сети (mDNS)
    api(libs.org.json) // на Android org.json встроен в платформу
    api("androidx.paging:paging-common:${libs.versions.androidx.paging.get()}")
    api("androidx.paging:paging-compose:${libs.versions.androidx.paging.get()}")
    api(libs.room.runtime)
    api(desk.sqlite.bundled)
    api(libs.datastore.preferences)

    ksp(libs.room.compiler)
    ksp(desk.dagger.compiler)
}
