import rook.jar.reference.CheckReferences
import rook.jar.reference.ServerLibraries
import rook.minecraft.PaperNetty

plugins {
    java
    id("com.gradleup.shadow")
}

val checkReferences =
    tasks.register<CheckReferences>("checkReferences") {
        description = "Checks references to Rook, its libraries and Netty."
        jar = tasks.shadowJar.flatMap { it.archiveFile }
        PaperNetty.releases.forEach { (minecraft, netty) ->
            val libraries = PaperNetty.coordinates(netty).map(dependencies::create).toTypedArray()
            servers.add(
                objects.newInstance<ServerLibraries>().apply {
                    release = minecraft
                    jars.from(configurations.detachedConfiguration(*libraries).apply { isTransitive = false })
                }
            )
        }
    }

tasks.check {
    dependsOn(checkReferences)
}
