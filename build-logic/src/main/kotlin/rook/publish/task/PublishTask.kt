package rook.publish.task

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Internal
import org.gradle.work.DisableCachingByDefault
import rook.publish.BuildPublisher
import rook.publish.platform.PublishPlatform
import rook.publish.platform.github.GitHubPlatform
import rook.publish.platform.github.GitHubReleases
import rook.publish.platform.modrinth.ModrinthPlatform
import rook.version.GitRepository

@DisableCachingByDefault(because = "Depends on the platforms")
abstract class PublishTask : DefaultTask() {

    @get:Internal abstract val dryRun: Property<Boolean>

    @get:Internal abstract val modrinthApi: Property<String>

    @get:Internal abstract val modrinthToken: Property<String>

    @get:Internal abstract val root: DirectoryProperty

    init {
        group = "publishing"
        notCompatibleWithConfigurationCache("The token must not be stored")
    }

    protected fun publisher(): BuildPublisher =
        BuildPublisher(platforms(), GitRepository(root.get().asFile), dryRun.get(), logger)

    protected fun releases(): GitHubReleases = GitHubReleases(dryRun.get(), logger)

    private fun platforms(): List<PublishPlatform> {
        val github = GitHubPlatform(releases())
        val token = modrinthToken.orNull?.ifEmpty { null }
        if (token == null && !dryRun.get()) {
            logger.lifecycle("Only using GitHub: MODRINTH_TOKEN is not set")
            return listOf(github)
        }
        return listOf(ModrinthPlatform(modrinthApi.get(), token, dryRun.get(), logger), github)
    }
}
