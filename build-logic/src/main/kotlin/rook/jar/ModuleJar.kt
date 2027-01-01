package rook.jar

import java.io.File
import org.gradle.api.Project
import org.gradle.api.attributes.Bundling
import org.gradle.api.attributes.Usage
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.named

fun Project.moduleJar(module: String): Provider<File> = jarOf(module, Bundling.EXTERNAL)

fun Project.shippedJar(module: String): Provider<File> = jarOf(module, Bundling.SHADOWED)

private fun Project.jarOf(module: String, bundling: String): Provider<File> {
    val jar = configurations.detachedConfiguration(dependencies.project(mapOf("path" to module)))
    jar.isTransitive = false
    jar.attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(bundling))
    }
    return jar.elements.map { it.single().asFile }
}
