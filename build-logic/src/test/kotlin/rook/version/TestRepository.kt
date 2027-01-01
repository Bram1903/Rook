package rook.version

import java.io.File

/** A Git repository to try a version on. */
class TestRepository(val root: File) {

    init {
        if (!root.exists()) {
            root.mkdirs()
            git("init", "--initial-branch=main")
        }
    }

    fun raise(line: String) {
        root.resolve("gradle.properties").writeText("version=$line\n")
        commitAll("raise to $line")
    }

    fun commit(subject: String) {
        root.resolve(subject.filter { it.isLetter() }).writeText(subject)
        commitAll(subject)
    }

    fun git(vararg arguments: String): String {
        val settings =
            listOf("user.name=Test", "user.email=test@example.com", "commit.gpgsign=false", "core.hooksPath=/dev/null")
        val command = buildList {
            add("git")
            settings.forEach { addAll(listOf("-c", it)) }
            addAll(arguments)
        }
        val process = ProcessBuilder(command).directory(root).redirectErrorStream(true)
        process.environment().keys.removeIf { it.startsWith("GIT_") }
        val running = process.start()
        val output = running.inputStream.bufferedReader().readText().trim()
        check(running.waitFor() == 0) { output }
        return output
    }

    private fun commitAll(message: String) {
        git("add", ".")
        git("commit", "-m", message)
    }
}
