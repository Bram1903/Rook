package rook.publish

import java.io.File
import org.gradle.api.GradleException
import org.gradle.api.logging.Logger
import rook.publish.platform.PublishPlatform
import rook.version.GitRepository
import rook.version.GitVersion

class BuildPublisher(
    private val platforms: List<PublishPlatform>,
    private val repository: GitRepository,
    private val dryRun: Boolean,
    private val logger: Logger,
) {

    fun publish(build: GitVersion, minecraft: List<String>, jar: File) {
        val version = BuildVersion.of("${build.base}.${build.commits}")!!
        for (platform in platforms) {
            val published = platform.builds()
            if (published.any { it.version == version }) {
                logger.lifecycle("$version is already on ${platform.name}")
                continue
            }
            PublishRules.problem(build, repository, published, platform.name)?.let { reject(it) }
            val changelog = Changelog(repository).between(published.firstOrNull()?.commit, build.commit)
            platform.publish(NewBuild(version, build.commit, minecraft, changelog, jar))
        }
    }

    fun release(requested: String) {
        val published = platforms.associateWith { it.builds() }
        val builds = published.values.flatten().sortedByDescending { it.version }
        val build = if (requested.isEmpty()) newestAlpha(builds) else find(builds, requested)
        val commit = build.commit ?: throw GradleException("${build.version} has no commit")
        val before = builds.firstOrNull { it.released && it.version < build.version }
        val changelog = Changelog(repository).between(before?.commit, commit)
        forEachWith(build.version, published) { platform, there -> platform.release(there, changelog) }
    }

    fun withdraw(requested: String) {
        val published = platforms.associateWith { it.builds() }
        val version = find(published.values.flatten(), requested).version
        if (published.values.flatten().none { it.version == version && it.released }) {
            throw GradleException("$version is not a release")
        }
        forEachWith(version, published) { platform, there -> platform.withdraw(there) }
    }

    private fun forEachWith(
        version: BuildVersion,
        published: Map<PublishPlatform, List<PublishedBuild>>,
        change: (PublishPlatform, PublishedBuild) -> Unit,
    ) {
        for ((platform, builds) in published) {
            val there = builds.find { it.version == version }
            if (there == null) {
                logger.lifecycle("$version is not on ${platform.name}")
            } else {
                change(platform, there)
            }
        }
    }

    private fun newestAlpha(builds: List<PublishedBuild>): PublishedBuild =
        builds.firstOrNull { !it.released } ?: throw GradleException("No alpha to release")

    private fun find(builds: List<PublishedBuild>, requested: String): PublishedBuild {
        val version =
            BuildVersion.of(requested)
                ?: throw GradleException("Invalid version \"$requested\", expected one such as 1.0.412")
        return builds.find { it.version == version } ?: throw GradleException("$version is not published")
    }

    private fun reject(problem: String) {
        if (!dryRun) {
            throw GradleException("Failed to publish: $problem")
        }
        logger.lifecycle("Would not publish: $problem")
    }
}
