package rook.publish

import rook.version.GitRepository

class Changelog(private val repository: GitRepository) {

    fun between(since: String?, until: String): String {
        val known = since != null && repository.git("rev-parse", "--verify", "--quiet", "$since^{commit}").isNotEmpty()
        val range = if (known) arrayOf("$since..$until") else arrayOf("-1", until)
        return of(repository.git("log", "--no-merges", "--format=%s", *range).lines().filter { it.isNotBlank() })
    }

    companion object {

        private val SUBJECT = Regex("(\\w+)(?:\\([^)]*\\))?!?: (.+)")
        private val GROUPS = linkedMapOf("fix" to "Fixes", "feat" to "Additions")
        private const val REST = "Other changes"

        fun of(subjects: List<String>): String {
            val byGroup = subjects.groupBy({ group(it) }, { line(it) })
            return (GROUPS.values + REST)
                .mapNotNull { group -> byGroup[group]?.let { "### $group\n\n${it.joinToString("\n")}" } }
                .joinToString("\n\n")
                .ifEmpty { "No changes." }
        }

        private fun group(subject: String): String = GROUPS[SUBJECT.matchEntire(subject)?.groupValues?.get(1)] ?: REST

        private fun line(subject: String): String {
            val text = SUBJECT.matchEntire(subject)?.groupValues?.get(2) ?: subject
            return "- " + text.replaceFirstChar { it.uppercase() }
        }
    }
}
