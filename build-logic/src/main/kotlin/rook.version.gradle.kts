import rook.version.gitVersion

plugins {
    java
}

version = gitVersion().get().toString()

// every commit names its jar anew, and what installs Rook takes the one jar it finds
val deleteOldJars =
    tasks.register<Delete>("deleteOldJars") {
        description = "Deletes jars of other versions."
        val current = provider { tasks.withType<Jar>().map { it.archiveFileName.get() } }
        delete(fileTree(layout.buildDirectory.dir("libs")) { include("*.jar") }.filter { it.name !in current.get() })
    }

tasks.withType<Jar>().configureEach {
    dependsOn(deleteOldJars)
}
