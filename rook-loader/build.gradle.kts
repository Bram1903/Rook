import rook.jar.shippedJar
import xyz.jpenilla.runpaper.task.RunServer

plugins {
    id("rook.java")
    id("rook.paper.plugin")
}

description =
    "Optional alternative to installing rook-plugin directly. Finds the Rook jar to run, and holds none itself."

version = providers.gradleProperty("loaderVersion").get()

dependencies {
    implementation(projects.rookBoot)
    compileOnly(libs.paper.api)
    testImplementation(libs.paper.api)
}

paper {
    name = "RookLoader"
    version = project.version.toString()
    // a plugin that depends on Rook finds it under that name with the loader too
    provides = listOf("Rook")
    main = "ac.rook.loader.RookLoader"
    loader = "ac.rook.loader.RookPluginLoader"
}

tasks.shadowJar {
    archiveBaseName = "Rook-Loader"
    // the contract comes from the Rook that runs
    exclude("ac/rook/boot/**")
    // Rook has a newer copy, which the loader's would hide
    relocate("ac.rook.platform", "ac.rook.loader.platform")
    relocate("ac.rook.jar", "ac.rook.loader.jar")
    // Paper skips the remap of a jar in the Mojang namespace
    manifest {
        attributes("paperweight-mappings-namespace" to "mojang")
    }
}

val rookJar = shippedJar(":rook-plugin")

tasks.withType<RunServer>().configureEach {
    val rook = rookJar
    val folder = runDirectory.dir("plugins/RookLoader")
    inputs.file(rook)
    doFirst {
        val config = folder.get().file("loader.yml").asFile
        rook.get().copyTo(config.resolveSibling("local/Rook-dev.jar"), overwrite = true)
        if (!config.exists()) {
            config.writeText("channel: local\n")
        }
    }
}
