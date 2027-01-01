package rook.version

import java.io.File
import java.io.Serializable

/**
 * What a jar is built from: the version line of gradle.properties, and the number of commits since that line changed.
 * [modified] is a build no commit gives again: with uncommitted changes, without Git, or in a clone without its
 * history.
 */
data class GitVersion(
    val base: String,
    val commits: Int,
    val commit: String,
    val commitTime: Long,
    val modified: Boolean,
) : Serializable {

    override fun toString(): String = "$base.$commits" + if (modified) "-dev" else ""

    companion object {

        const val UNKNOWN = "unknown"
        private const val FILE = "gradle.properties"
        private val BASE = Regex("\\d+\\.\\d+")

        fun of(root: File, base: String): GitVersion {
            require(BASE.matches(base)) { "version in $FILE is $base, not two numbers such as 1.0" }
            val repository = GitRepository(root)
            if (!repository.exists) {
                return GitVersion(base, commits = 0, commit = UNKNOWN, commitTime = 0, modified = true)
            }
            val raised = repository.git("log", "-1", "--format=%H", "-G^version=", "HEAD", "--", FILE)
            val commits = repository.git("rev-list", "--count", "$raised..HEAD").toIntOrNull()
            return GitVersion(
                base = base,
                commits = commits ?: 0,
                commit = repository.head,
                commitTime = repository.git("log", "-1", "--format=%ct", "HEAD").toLong(),
                modified = commits == null || repository.shallow || repository.modified,
            )
        }
    }
}
