package rook.publish.task

import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import rook.publish.platform.github.GitHubRelease
import rook.version.GitVersion

@DisableCachingByDefault(because = "Changes GitHub")
abstract class ReleaseLoader : PublishTask() {

    @get:Internal abstract val loaderVersion: Property<String>

    @get:Internal abstract val version: Property<GitVersion>

    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val jar: RegularFileProperty

    @TaskAction
    fun release() {
        val number = loaderVersion.get()
        val tag = "loader-$number"
        if (number.endsWith("-SNAPSHOT")) {
            logger.lifecycle("Not releasing RookLoader $number: snapshot")
        } else if (releases().exists(tag)) {
            logger.lifecycle("RookLoader $number is already released")
        } else {
            val release = GitHubRelease(tag, "RookLoader $number", NOTES, version.get().commit, preRelease = false)
            releases().create(release, jar.get().asFile)
        }
    }

    private companion object {
        const val NOTES = "Put it in `plugins` in place of Rook. It downloads Rook itself."
    }
}
