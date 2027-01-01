package rook.publish

import rook.version.GitRepository
import rook.version.GitVersion

object PublishRules {

    fun problem(
        build: GitVersion,
        repository: GitRepository,
        published: List<PublishedBuild>,
        platform: String,
    ): String? {
        val version = BuildVersion.of(build.toString())
        val newest = published.maxOfOrNull { it.version }
        return when {
            version == null -> "$build is a development build"
            !repository.onMain(build.commit) -> "${build.commit} is not on ${GitRepository.MAIN}"
            newest != null && version <= newest -> "$version is not newer than $newest on $platform"
            else -> null
        }
    }
}
