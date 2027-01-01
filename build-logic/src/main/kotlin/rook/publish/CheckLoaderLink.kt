package rook.publish

import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import rook.CheckTask
import rook.publish.platform.github.GitHubReleases

@CacheableTask
abstract class CheckLoaderLink : CheckTask() {

    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val readme: RegularFileProperty

    @get:Input abstract val loaderVersion: Property<String>

    override fun problems(): List<String> {
        val version = loaderVersion.get().removeSuffix("-SNAPSHOT")
        val expected = "loader-$version/Rook-Loader-$version.jar"
        val linked = LINK.findAll(readme.get().asFile.readText()).map { it.groupValues[1] }.toSet()
        return if (linked == setOf(expected)) emptyList() else listOf("README.md links to $linked, expected $expected")
    }

    private companion object {
        val LINK = Regex("https://github\\.com/${GitHubReleases.REPOSITORY}/releases/download/([^)\\s]+)")
    }
}
