plugins {
    id("rook.shared-java")
    id("rook.api.publish")
    id("rook.api.compatibility")
}

description = "The API of Rook, a free and source available anticheat for Minecraft."

version = providers.gradleProperty("apiVersion").get()

rookChecker.api = true

dependencies {
    compileOnly(libs.paper.api)
    compileOnlyApi(libs.jspecify)
    compileOnlyApi(libs.jetbrains.annotations)
}

tasks {
    compileJava {
        val internal = "ac.rook.api.recording.entry.internal"
        options.compilerArgs.addAll(listOf("-Xdoclint:all/protected", "-Xdoclint/package:-$internal", "-Werror"))
    }

    javadoc {
        exclude("**/internal/**")
        classpath += sourceSets.main.get().output
        val doclet = options as StandardJavadocDocletOptions
        doclet.addBooleanOption("Xdoclint:all", true)
        doclet.addBooleanOption("Werror", true)
        doclet.encoding = Charsets.UTF_8.name()
        doclet.windowTitle = "Rook API ${project.version}"
        doclet.docTitle = "Rook API ${project.version}"
    }

    check {
        dependsOn(javadoc)
    }
}
