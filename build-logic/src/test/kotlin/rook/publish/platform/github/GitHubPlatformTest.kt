package rook.publish.platform.github

import java.nio.file.Path
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.logging.Logging
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import rook.publish.BuildVersion
import rook.publish.NewBuild
import rook.publish.PublishedBuild

class GitHubPlatformTest {

    @TempDir lateinit var folder: Path

    private lateinit var github: GitHubPlatform

    @BeforeEach
    fun start() {
        val client = folder.resolve("gh").toFile()
        client.writeText(
            """
            #!/bin/sh
            echo "$*" >> $folder/gh.log
            release="$folder/releases/$3"
            [ ! -e $folder/offline ] || { echo "no connection" >&2; exit 1; }
            [ "$2" != create ] || mkdir -p "${'$'}release"
            [ -d "${'$'}release" ] || { echo "release not found" >&2; exit 1; }
            case "$2" in
                create | upload) cp "$4" "${'$'}release" ;;
                download) cat "${'$'}release/$5" ;;
            esac
            """
                .trimIndent() + "\n"
        )
        client.setExecutable(true)
        github = GitHubPlatform(GitHubReleases(false, Logging.getLogger("test"), client.path))
    }

    @Test
    fun aBuildIsAPreReleaseWithItsJarAndInTheList() {
        assertThat(github.builds()).isEmpty()
        publish("1.0.9")
        publish("1.0.10")

        assertThat(folder.resolve("releases/v1.0.10/Rook-1.0.10.jar")).hasContent("jar")
        assertThat(ran("create v1.0.10")).contains("--target $COMMIT", "--prerelease=true --latest=false")
        assertThat(github.builds()).containsExactly(build("1.0.10", "alpha"), build("1.0.9", "alpha"))
        assertThat(folder.resolve("releases/builds/builds.json"))
            .content()
            .contains("\"minecraft\":[\"26.3\",\"26.4\"],\"file\":\"Rook-1.0.10.jar\",\"sha512\":\"$JAR_SHA512\"")
    }

    @Test
    fun aReleaseCanBeWithdrawn() {
        publish("1.0.9")
        github.release(build("1.0.9", "alpha"), "notes")
        assertThat(ran("edit v1.0.9")).contains("--prerelease=false --latest --notes notes")
        assertThat(github.builds()).containsExactly(build("1.0.9", "release"))

        github.withdraw(build("1.0.9", "release"))
        assertThat(ran("edit v1.0.9 --prerelease=true")).isNotEmpty()
        assertThat(github.builds()).containsExactly(build("1.0.9", "alpha"))
    }

    @Test
    fun aListThatCannotBeReadIsNotReplaced() {
        publish("1.0.9")
        folder.resolve("offline").toFile().createNewFile()
        assertThatThrownBy { publish("1.0.10") }.hasMessageEndingWith("no connection")
        folder.resolve("offline").toFile().delete()
        assertThat(github.builds()).containsExactly(build("1.0.9", "alpha"))
    }

    private fun publish(number: String) {
        val jar = folder.resolve("Rook-$number.jar").toFile().apply { writeText("jar") }
        github.publish(NewBuild(BuildVersion.of(number)!!, COMMIT, listOf("26.3", "26.4"), "notes", jar))
    }

    private fun build(number: String, channel: String) =
        PublishedBuild("v$number", BuildVersion.of(number)!!, COMMIT.take(7), channel)

    private fun ran(command: String): String =
        folder.resolve("gh.log").toFile().readLines().filter { command in it }.joinToString("\n")

    private companion object {
        const val COMMIT = "ac4def4ac4def4ac4def4ac4def4ac4def4ac4de"
        const val JAR_SHA512 =
            "483365784455682e7e83c6e150e56dbe3f387a06c9d407b8253e4bdf8e0bd1fac8234e3973d4e59ff8c01cb969f25c0d08c5dc5bb967744b1a5813afe3c58fcc"
    }
}
