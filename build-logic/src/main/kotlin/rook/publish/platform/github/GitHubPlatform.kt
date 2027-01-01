package rook.publish.platform.github

import java.io.File
import java.nio.file.Files
import rook.publish.NewBuild
import rook.publish.PublishedBuild
import rook.publish.platform.PublishPlatform

class GitHubPlatform(private val releases: GitHubReleases) : PublishPlatform {

    override val name = "GitHub"

    override fun builds(): List<PublishedBuild> = list().builds()

    override fun publish(build: NewBuild) {
        val tag = "v${build.version}"
        if (releases.exists(tag)) {
            releases.upload(tag, build.jar)
        } else {
            val release = GitHubRelease(tag, "Rook ${build.version}", build.changelog, build.commit, preRelease = true)
            releases.create(release, build.jar)
        }
        save(list().with(build))
    }

    override fun release(build: PublishedBuild, changelog: String) {
        releases.edit(build.id, "--prerelease=false", "--latest", "--notes", changelog)
        save(list().withChannel(build.version, PublishedBuild.RELEASE))
    }

    override fun withdraw(build: PublishedBuild) {
        releases.edit(build.id, "--prerelease=true")
        save(list().withChannel(build.version, PublishedBuild.ALPHA))
    }

    private fun list(): BuildList = BuildList.of(releases.read(LIST_TAG, LIST_FILE) ?: "[]")

    private fun save(list: BuildList) {
        val folder = Files.createTempDirectory("rook-builds").toFile()
        try {
            val file = File(folder, LIST_FILE).apply { writeText(list.json()) }
            if (releases.exists(LIST_TAG)) {
                releases.upload(LIST_TAG, file)
            } else {
                releases.create(GitHubRelease(LIST_TAG, "Build list", LIST_NOTES, "main", preRelease = true), file)
            }
        } finally {
            folder.deleteRecursively()
        }
    }

    private companion object {
        const val LIST_TAG = "builds"
        const val LIST_FILE = "builds.json"
        const val LIST_NOTES = "The list Rook and RookLoader find builds in. It is no build itself."
    }
}
