package rook.version

import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.kotlin.dsl.of

/** Gradle runs this for every build, so a new commit never gets the configuration cached for the one before it. */
abstract class GitVersionSource : ValueSource<GitVersion, GitVersionSource.Parameters> {

    interface Parameters : ValueSourceParameters {
        val root: DirectoryProperty
        val base: Property<String>
    }

    override fun obtain(): GitVersion = GitVersion.of(parameters.root.get().asFile, parameters.base.get())
}

fun Project.gitVersion(): Provider<GitVersion> =
    providers.of(GitVersionSource::class) {
        parameters.root.set(rootDir)
        parameters.base.set(providers.gradleProperty("version"))
    }
