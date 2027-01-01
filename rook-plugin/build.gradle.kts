import net.minecrell.pluginyml.bukkit.BukkitPluginDescription.Permission.Default
import rook.jar.license.BundledCode

plugins {
    id("rook.java")
    id("rook.version")
    id("rook.paper.plugin")
    id("rook.reference-check")
    alias(libs.plugins.paperweight.userdev)
}

description = "The anticheat. Installable on its own, or run by the loader."

dependencies {
    paperweight.paperDevBundle(libs.versions.paper.get())
    implementation(projects.rookApi)
    implementation(projects.rookBoot)
    implementation(projects.rookCore)
    implementation(projects.rookProtocol)
    implementation(libs.bstats.bukkit)
    compileOnly(libs.placeholderapi) { isTransitive = false }
    compileOnly(libs.luckperms.api)
    compileOnly(libs.viaversion.api) { isTransitive = false }
    compileOnly(libs.viaversion.common) { isTransitive = false }
    compileOnly(libs.litebans.api) { isTransitive = false }
    compileOnly(libs.advancedban.bukkit) { isTransitive = false }
    compileOnly(libs.advancedban.core) { isTransitive = false }

    testRuntimeOnly(libs.fastutil)
    testImplementation(libs.placeholderapi) { isTransitive = false }
    testImplementation(libs.litebans.api) { isTransitive = false }
}

val staffPermissions =
    mapOf(
        "rook.alerts" to "See alerts",
        "rook.alerts.storage" to "See when recordings cannot be stored",
        "rook.alerts.update" to "See when an update is available",
        "rook.command.alerts" to "Toggle alerts with /rook alerts",
        "rook.command.connection" to "See and toggle connection alerts with /rook connection",
        "rook.command.test" to "See your own flags immediately with /rook test",
        "rook.command.gui" to "Open the GUI with /rook gui",
        "rook.gui.players" to "See the players online and their profiles in the GUI",
        "rook.gui.recordings" to "See and share the saved recordings in the GUI",
        "rook.gui.recordings.download" to "Export recordings",
        "rook.gui.recordings.delete" to "Delete saved recordings in the GUI",
        "rook.command.info" to "See the client, mods, flags and mitigations of a player with /rook info",
        "rook.command.mods" to "See the detected mods of a player with /rook mods",
        "rook.command.reload" to "Reload the configuration with /rook reload",
        "rook.command.webhook" to "Send a test message with /rook webhook test",
        "rook.command.record" to "Manage recordings with /rook record and in the GUI",
        "rook.command.replay" to "Watch recordings with /rook replay",
        "rook.command.debug" to "Add lag to a player with /rook debug lag and measure CPU usage with /rook debug monitor",
    )

paper {
    main = "ac.rook.plugin.RookPlugin"
    loader = "ac.rook.plugin.RookPluginLoader"
    permissions {
        staffPermissions.forEach { (name, purpose) ->
            register(name) {
                description = purpose
                default = Default.OP
            }
        }
    }
}

tasks.shadowJar {
    archiveBaseName = "Rook"
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    mergeServiceFiles()
    // the ac.rook.boot that starts it. Goes up, here and in the loader, once an older loader can no longer do it
    manifest {
        attributes("Rook-Contract" to "1")
    }
    // bStats refuses to start from its original package
    relocate("org.bstats", "ac.rook.libs.bstats")
    exclude("META-INF/*.SF", "META-INF/*.DSA", "META-INF/*.RSA", "META-INF/*.kotlin_module", "META-INF/LICENSE")
}

bundledLicenses {
    code.addAll(BundledCode.ROOK_API, BundledCode.BSTATS)
}
