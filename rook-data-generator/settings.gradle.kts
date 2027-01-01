pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
        mavenCentral()
    }
    includeBuild("../build-logic")
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.2"
}

dependencyResolutionManagement {
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

rootProject.name = "rook-data-generator"

include("extracted", "extractor", "writer")

fun projectOf(release: String) = "minecraft-" + release.replace('.', '-')

val releases = file("releases.txt").readLines()

stonecutter.create("extractor") {
    releases.forEach { version(projectOf(it), it) }
    vcsVersion = projectOf(releases.last())
}
