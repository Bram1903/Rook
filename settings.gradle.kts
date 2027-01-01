pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://maven.fabricmc.net/")
    }
    includeBuild("build-logic")
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

rootProject.name = "Rook"

include(
    ":rook-api",
    ":rook-boot",
    ":rook-core",
    ":rook-loader",
    ":rook-plugin",
    ":rook-protocol",
)

val generator = providers.gradleProperty("rook.generator")
    .orElse(providers.environmentVariable("ROOK_GENERATOR"))
    .map { it.toBoolean() }
    .getOrElse(false)

if (generator) {
    includeBuild(".") // lets the generator use rook-protocol
    includeBuild("rook-data-generator")
}

if (file(".git").exists() && file(".githooks/pre-commit").isFile) {
    fun git(vararg arguments: String): String =
        runCatching {
            providers.exec {
                workingDir = settingsDir
                commandLine("git", *arguments)
                isIgnoreExitValue = true
            }.standardOutput.asText.get().trim()
        }.getOrDefault("")

    if (git("config", "--get", "core.hooksPath") != ".githooks") {
        git("config", "core.hooksPath", ".githooks")
    }
}
