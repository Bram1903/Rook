package rook.publish.task

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.VerificationException
import org.gradle.work.DisableCachingByDefault
import rook.publish.ApiRelease
import rook.publish.platform.MavenCentral
import rook.version.GitRepository

@DisableCachingByDefault(because = "Depends on Maven Central and Git")
abstract class CheckApiRelease : DefaultTask() {

    @get:Internal abstract val module: Property<String>

    @get:Internal abstract val version: Property<String>

    @get:Internal abstract val released: Property<String>

    @get:Internal abstract val workflow: Property<Boolean>

    @get:Internal abstract val central: Property<String>

    @get:Internal abstract val root: DirectoryProperty

    init {
        group = "publishing"
    }

    @TaskAction
    fun check() {
        val (group, name) = module.get().split(":")
        val problems =
            ApiRelease.problems(
                version = version.get(),
                compared = released.get(),
                onCentral = MavenCentral(central.get()).versions(group, name),
                repository = GitRepository(root.get().asFile),
                workflow = workflow.get(),
            )
        if (problems.isNotEmpty()) {
            throw VerificationException(problems.joinToString("\n"))
        }
    }
}
