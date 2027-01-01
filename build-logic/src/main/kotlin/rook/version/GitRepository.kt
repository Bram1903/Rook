package rook.version

import java.io.File

class GitRepository(private val root: File) {

    /** False for sources without their history, also where they lie inside another repository. */
    val exists: Boolean
        get() = root.resolve(".git").exists() && head.isNotEmpty()

    val head: String
        get() = git("rev-parse", "--verify", "--quiet", "HEAD")

    val shallow: Boolean
        get() = git("rev-parse", "--is-shallow-repository") != "false"

    val modified: Boolean
        get() = git("status", "--porcelain").isNotEmpty()

    fun onMain(commit: String): Boolean = git("branch", "--remotes", "--contains", commit, "--list", MAIN).isNotEmpty()

    fun git(vararg arguments: String): String {
        // a history grafted on in one clone would count towards its version there
        val builder =
            ProcessBuilder("git", "--no-replace-objects", *arguments)
                .directory(root)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
        // a hook sets these to the repository it runs for
        builder.environment().keys.removeIf { it.startsWith("GIT_") }
        return runCatching {
                val process = builder.start()
                process.outputStream.close()
                val output = process.inputStream.bufferedReader().readText().trim()
                if (process.waitFor() == 0) output else ""
            }
            .getOrDefault("")
    }

    companion object {
        const val MAIN = "origin/main"
    }
}
