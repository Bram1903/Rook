package rook

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.VerificationException

abstract class CheckTask : DefaultTask() {

    /** An empty file, since Gradle remembers only a task that writes one. */
    @get:OutputFile abstract val passed: RegularFileProperty

    init {
        group = "verification"
        passed.convention(project.layout.buildDirectory.file("checks/$name"))
    }

    protected abstract fun problems(): List<String>

    @TaskAction
    fun check() {
        val problems = problems()
        if (problems.isNotEmpty()) {
            throw VerificationException(problems.joinToString("\n"))
        }
        passed.get().asFile.writeText("")
    }
}
