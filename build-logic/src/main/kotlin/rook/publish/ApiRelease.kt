package rook.publish

import rook.version.GitRepository

/** What stops a release of the API. Maven Central never lets one be changed or deleted. */
object ApiRelease {

    fun problems(
        version: String,
        compared: String,
        onCentral: List<String>,
        repository: GitRepository,
        workflow: Boolean,
    ): List<String> = buildList {
        val number = BuildVersion.of(version)
        val newest = onCentral.mapNotNull(BuildVersion::of).maxOrNull()
        if (workflow) {
            add("The API is released from a maintainer's machine, never by a workflow")
        }
        if (number == null) {
            add("apiVersion is $version, not a release such as 1.0.0")
        } else if (newest != null && number <= newest) {
            add("apiVersion is $version, which is not newer than $newest on Maven Central")
        }
        if (compared != newest?.toString().orEmpty()) {
            add("apiReleased is '$compared', but the newest API on Maven Central is '${newest ?: ""}'")
        }
        if (repository.modified) {
            add("There are uncommitted changes")
        }
        if (!repository.onMain(repository.head)) {
            add("${repository.head} is not on ${GitRepository.MAIN}")
        }
    }
}
