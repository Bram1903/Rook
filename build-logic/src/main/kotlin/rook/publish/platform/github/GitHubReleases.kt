package rook.publish.platform.github

import java.io.File
import org.gradle.api.GradleException
import org.gradle.api.logging.Logger

class GitHubReleases(private val dryRun: Boolean, private val logger: Logger, private val client: String = "gh") {

    fun exists(tag: String): Boolean = found(run("view", tag))

    fun create(release: GitHubRelease, file: File) {
        change(
            "create",
            release.tag,
            file.path,
            "--target",
            release.target,
            "--title",
            release.title,
            "--notes",
            release.notes,
            "--prerelease=${release.preRelease}",
            "--latest=false",
        )
    }

    fun edit(tag: String, vararg changes: String) {
        change("edit", tag, *changes)
    }

    fun upload(tag: String, file: File) {
        change("upload", tag, file.path, "--clobber")
    }

    fun read(tag: String, file: String): String? {
        val result = run("download", tag, "--pattern", file, "--output", "-")
        return if (found(result)) result.output else null
    }

    private fun change(vararg arguments: String) {
        if (dryRun) {
            val words = arguments.joinToString(" ") { if (it.contains(' ')) "\"$it\"" else it }
            logger.lifecycle("Would run: gh release $words")
            return
        }
        val result = run(*arguments)
        if (result.status != 0) {
            throw failure(result)
        }
    }

    private fun found(result: Result): Boolean =
        when {
            result.status == 0 -> true
            result.error.contains("release not found") -> false
            else -> throw failure(result)
        }

    private fun failure(result: Result) = GradleException("Failed to run gh release ${result.command}: ${result.error}")

    private fun run(vararg arguments: String): Result {
        val errors = File.createTempFile("gh-", ".log")
        try {
            val process =
                ProcessBuilder(client, "release", *arguments, "--repo", REPOSITORY).redirectError(errors).start()
            process.outputStream.close()
            val output = process.inputStream.bufferedReader().readText()
            val status = process.waitFor()
            return Result(arguments.take(2).joinToString(" "), status, output, errors.readText().trim())
        } finally {
            errors.delete()
        }
    }

    private class Result(val command: String, val status: Int, val output: String, val error: String)

    companion object {
        const val REPOSITORY = "Bram1903/Rook"
    }
}
