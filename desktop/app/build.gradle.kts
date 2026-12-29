plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.composeCompiler)
    alias(desk.plugins.compose.mp)
}

dependencies {
    implementation(project(":shared"))
    implementation(desk.vlcj)
    implementation(desk.jna.platform)
    implementation(compose.desktop.currentOs)
}

// ---- VLC внутри установки -----------------------------------------------------------------
// Плеер работает на libvlc. Чтобы пользователю не нужно было ставить VLC отдельно, в установщик
// кладётся копия libvlc с плагинами (без интерфейсов VLC, стриминга и визуализаций).
// Источник — установленный 64-битный VLC 3.x (можно указать -Pyummytv.vlcSource=<папка>).
val vlcSource = providers.gradleProperty("yummytv.vlcSource").orElse("C:/Program Files/VideoLAN/VLC")
val vlcRuntimeRoot = layout.buildDirectory.dir("vlc-runtime")
val vlcExcludedPluginDirs = listOf(
    "gui", "access_output", "stream_out", "visualization", "video_splitter",
    "control", "services_discovery", "mux", "lua",
)

val prepareVlcRuntime by tasks.registering(Sync::class) {
    description = "Копирует libvlc и нужные плагины VLC в ресурсы приложения."
    val source = file(vlcSource.get())
    doFirst {
        check(File(source, "libvlc.dll").isFile) {
            "VLC не найден в $source. Установите VLC 3.x (64-бит) или укажите -Pyummytv.vlcSource=<папка VLC>."
        }
    }
    from(source) {
        include("libvlc.dll", "libvlccore.dll", "COPYING.txt", "AUTHORS.txt", "README.txt")
        include("plugins/**")
        exclude("plugins/plugins.dat")
        vlcExcludedPluginDirs.forEach { exclude("plugins/$it/**") }
    }
    // plugins.dat не кладём: в нём время изменения файлов, которое при упаковке и установке меняется,
    // и VLC счёл бы кэш устаревшим. Без кэша VLC сам просматривает плагины при запуске.
    into(vlcRuntimeRoot.map { it.dir("windows/vlc") })
}

compose.desktop {
    application {
        mainClass = "su.afk.yummy.tv.desktop.MainKt"
        jvmArgs += listOf(
            "-Xmx1024m", "-Dfile.encoding=UTF-8", "-Dsun.stdout.encoding=UTF-8",
            "-Dyummytv.desktopVersion=" + providers.gradleProperty("yummytv.msiVersion").get(),
        )
        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Msi)
            packageName = "YummyTV"
            packageVersion = providers.gradleProperty("yummytv.msiVersion").get()
            description = "YummyTV for Windows by StreaMeX & Claude. Based on YummyTV — https://github.com/Helandy/YummyTV"
            vendor = "StreaMeX & Claude"
            copyright = "Based on YummyTV — https://github.com/Helandy/YummyTV (CC BY-NC 4.0). Windows fork: StreaMeX & Claude."
            licenseFile.set(rootProject.file("installer/LICENSE-INSTALLER.rtf"))
            appResourcesRootDir.set(vlcRuntimeRoot)
            modules(
                "java.instrument", "java.management", "java.naming", "java.net.http", "java.prefs",
                "java.sql", "jdk.httpserver", "jdk.unsupported", "jdk.crypto.ec", "jdk.accessibility",
                "jdk.zipfs", "jdk.management",
            )
            windows {
                iconFile.set(rootProject.file("installer/yummytv.ico"))
                menu = true
                menuGroup = "YummyTV"
                shortcut = true
                dirChooser = true
                perUserInstall = false
                upgradeUuid = "6f1c2b0e-3d0a-4c51-9b8e-2a7f5a1d9c42"
            }
        }
    }
}

tasks.matching { it.name == "prepareAppResources" }.configureEach { dependsOn(prepareVlcRuntime) }

// Установщик jpackage не помнит папку установки: при обновлении предлагает C:\Program Files.
// patch-msi.ps1 дописывает в MSI поиск папки уже установленной версии (подробности в скрипте).
val patchMsiScript = rootProject.file("installer/patch-msi.ps1")
tasks.matching { it.name == "packageMsi" }.configureEach {
    inputs.file(patchMsiScript)
    doLast {
        val msiDir = outputs.files.files.firstOrNull { it.isDirectory } ?: error("Нет папки с MSI")
        val msi = msiDir.walkTopDown().firstOrNull { it.extension == "msi" } ?: error("MSI не найден в $msiDir")
        val process = ProcessBuilder(
            "powershell", "-NoProfile", "-ExecutionPolicy", "Bypass",
            "-File", patchMsiScript.absolutePath, "-Msi", msi.absolutePath,
        ).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        logger.lifecycle(output.trim())
        check(process.waitFor() == 0) { "patch-msi.ps1 завершился с ошибкой" }
    }
}

// NOTICE и LICENSE исходного проекта — обязательны для производной работы (CC BY-NC 4.0).
tasks.named<ProcessResources>("processResources") {
    from(rootDir.parentFile) {
        include("NOTICE", "LICENSE")
        into("legal")
    }
    from(rootProject.file("installer/THIRD-PARTY-NOTICES.txt")) { into("legal") }
}