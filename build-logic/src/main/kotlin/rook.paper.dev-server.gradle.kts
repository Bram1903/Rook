import org.gradle.accessors.dm.LibrariesForLibs
import xyz.jpenilla.runpaper.task.RunServer

plugins {
    java
    id("com.gradleup.shadow")
    id("xyz.jpenilla.run-paper")
}

val libs = the<LibrariesForLibs>()
val toolchains = extensions.getByType<JavaToolchainService>()

val default = "1.21.11"
val others = listOf("26.1.2", "26.2", "26.3", "26.4", "26.4.1")
val folia = "26.3"

fun RunServer.configureFor(version: String, server: String = "Paper") {
    group = "rook"
    description = "Runs a $server $version dev server with Rook installed."

    minecraftVersion(version)
    runDirectory = layout.projectDirectory.dir("run/$version")
    javaLauncher = toolchains.launcherFor { languageVersion = JavaLanguageVersion.of(libs.versions.java.get()) }

    jvmArgs("-Dcom.mojang.eula.agree=true")
    // an IDE's run console is no terminal, so the server would print without colour
    jvmArgs("-Dterminal.ansi=true", "-Dnet.kyori.ansi.colorLevel=truecolor")
    pluginJars(tasks.shadowJar.flatMap { it.archiveFile })

    downloadPlugins {
        modrinth("viaversion", libs.versions.viaversion.get())
        modrinth("viabackwards", libs.versions.viaversion.get())
        modrinth("luckperms", "v${libs.versions.luckperms.server.get()}-bukkit")
        modrinth("essentialsx", "2.22.1")
        // FastAsyncWorldEdit crashes 26.4
        if (version.startsWith("26.4")) {
            modrinth("worldedit", "zKJ4fmA9") // 7.4.7-beta-01
        } else {
            modrinth("fastasyncworldedit", "2.16.3")
        }
    }
}

tasks.runServer {
    configureFor(default)
}

others.forEach { version ->
    tasks.register<RunServer>("runServer${version.replace('.', '_')}") {
        configureFor(version)
    }
}

runPaper.folia.registerTask {
    configureFor(folia, server = "Folia")
    runDirectory = layout.projectDirectory.dir("run/folia-$folia")
}
