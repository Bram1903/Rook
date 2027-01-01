package rook.publish.task

import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import rook.version.GitVersion

@DisableCachingByDefault(because = "Changes the platforms")
abstract class PublishBuild : PublishTask() {

    @get:Internal abstract val version: Property<GitVersion>

    @get:Internal abstract val minecraft: ListProperty<String>

    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val jar: RegularFileProperty

    @TaskAction
    fun publish() {
        publisher().publish(version.get(), minecraft.get(), jar.get().asFile)
    }
}
