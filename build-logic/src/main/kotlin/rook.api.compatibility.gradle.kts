import me.champeau.gradle.japicmp.JapicmpTask

plugins {
    `java-library`
}

val released = providers.gradleProperty("apiReleased").map { it.trim() }.filter { it.isNotEmpty() }

// the released jar has the coordinates of this project, which any other configuration resolves to the project itself
val baseline =
    configurations.detachedConfiguration().apply {
        isTransitive = false
        dependencies.addAllLater(
            released
                .map { listOf(project.dependencies.create("${project.group}:${project.name}:$it")) }
                .orElse(emptyList())
        )
    }

val apiCompatibility =
    tasks.register<JapicmpTask>("apiCompatibility") {
        group = "verification"
        description = "Checks that a plugin built with the last released API still works and compiles."

        val hasRelease = released.isPresent
        onlyIf("a release exists to compare with") { hasRelease }
        oldClasspath.from(baseline)
        newClasspath.from(tasks.jar)
        onlyModified = true
        ignoreMissingClasses = true
        packageExcludes = listOf("*.internal")
        annotationExcludes = listOf("@org.jetbrains.annotations.ApiStatus\$Experimental")
        failOnSourceIncompatibility = true
        // only Rook implements the interfaces that gain methods
        compatibilityChangeExcludes = listOf("METHOD_ADDED_TO_INTERFACE")
        failOnModification = released.map { it.major() == project.version.toString().major() }.orElse(false)
        txtOutputFile = layout.buildDirectory.file("reports/japicmp/${project.name}.txt")
    }

fun String.major(): String = substringBefore('.')

tasks.check {
    dependsOn(apiCompatibility)
}
