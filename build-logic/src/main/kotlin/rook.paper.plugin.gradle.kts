import net.minecrell.pluginyml.paper.PaperPluginDescription.RelativeLoadOrder
import rook.jar.AddChecksum
import rook.jar.moduleJar

plugins {
    java
    id("de.eldoria.plugin-yml.paper")
    id("com.gradleup.shadow")
    id("rook.bundled-licenses")
    id("rook.paper.dev-server")
}

val integrations = listOf("ViaVersion", "PlaceholderAPI", "LuckPerms", "LiteBans", "AdvancedBan")

paper {
    name = "Rook"
    version = project.version.toString()
    description = rootProject.description

    apiVersion = "1.21.11"
    foliaSupported = true
    author = "Bram"
    contributors = listOf("Lucky", "OutDev", "Theo", "Fuzz")
    website = "https://rook.ac"

    serverDependencies {
        integrations.forEach { plugin ->
            register(plugin) {
                required = false
                joinClasspath = true
                load = RelativeLoadOrder.BEFORE
            }
        }
    }
}

tasks.jar {
    archiveClassifier = "thin"
}

val bootJar = files(moduleJar(":rook-boot"))

tasks.shadowJar {
    archiveClassifier = ""
    inputs.files(bootJar)
    doLast(AddChecksum(bootJar))
}
