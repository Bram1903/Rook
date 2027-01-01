package rook.publish

import java.nio.file.Path
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.logging.Logging
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import rook.publish.platform.PublishPlatform
import rook.version.GitRepository
import rook.version.GitVersion
import rook.version.TestRepository

class BuildPublisherTest {

    @TempDir lateinit var folder: Path

    private val first = TestPlatform("First")
    private val second = TestPlatform("Second")
    private lateinit var main: TestRepository
    private lateinit var clone: TestRepository

    @BeforeEach
    fun clone() {
        main = TestRepository(folder.resolve("main").toFile())
        main.raise("1.0")
        main.commit("fix: a")
        main.git("clone", main.root.path, folder.resolve("clone").toString())
        clone = TestRepository(folder.resolve("clone").toFile())
    }

    @Test
    fun aBuildIsPublishedOnEveryPlatformThatLacksIt() {
        publish(first)
        push("feat: b")
        publish(first)
        publish(first, second)
        assertThat(first.changes).containsExactly("add 1.0.1: - A", "add 1.0.2: - B")
        assertThat(second.changes).containsExactly("add 1.0.2: - B")
    }

    @Test
    fun theNewestAlphaIsReleasedWithEverythingSinceTheLastRelease() {
        publish(first, second)
        publisher(first, second).release("")
        push("fix: b")
        publish(first, second)
        push("feat: c")
        publish(first, second)
        first.changes.clear()

        publisher(first, second).release("")
        assertThat(first.changes).containsExactly("release 1.0.3: - B - C")
        assertThat(second.changes).endsWith("release 1.0.3: - B - C")
    }

    @Test
    fun aBuildChangesOnlyWhereItIs() {
        publish(first)
        push("fix: b")
        publish(first, second)
        publisher(first, second).release("1.0.1")
        publisher(first, second).withdraw("1.0.1")
        assertThat(first.changes).endsWith("release 1.0.1: - A", "withdraw 1.0.1")
        assertThat(second.changes).containsExactly("add 1.0.2: - B")
    }

    @Test
    fun aWrongVersionChangesNothing() {
        publish(first)
        first.changes.clear()
        assertThatThrownBy { publisher(first).withdraw("") }.hasMessageContaining("Invalid version")
        assertThatThrownBy { publisher(first).withdraw("1.0.1") }.hasMessage("1.0.1 is not a release")
        assertThatThrownBy { publisher(first).release("1.0.9") }.hasMessage("1.0.9 is not published")
        clone.commit("fix: not pushed")
        assertThatThrownBy { publish(first) }.hasMessageEndingWith("is not on origin/main")
        assertThat(first.changes).isEmpty()
    }

    private fun push(subject: String) {
        main.commit(subject)
        clone.git("pull", "--ff-only")
    }

    private fun publish(vararg platforms: PublishPlatform) {
        publisher(*platforms).publish(GitVersion.of(clone.root, "1.0"), listOf("26.4"), folder.toFile())
    }

    private fun publisher(vararg platforms: PublishPlatform) =
        BuildPublisher(platforms.toList(), GitRepository(clone.root), false, Logging.getLogger("test"))

    private class TestPlatform(override val name: String) : PublishPlatform {

        val changes = mutableListOf<String>()
        private val builds = mutableMapOf<BuildVersion, PublishedBuild>()

        override fun builds(): List<PublishedBuild> = builds.values.sortedByDescending { it.version }

        override fun publish(build: NewBuild) {
            builds[build.version] = PublishedBuild("id", build.version, build.shortCommit, PublishedBuild.ALPHA)
            changes += "add ${build.version}: ${lines(build.changelog)}"
        }

        override fun release(build: PublishedBuild, changelog: String) {
            builds[build.version] = build.copy(channel = PublishedBuild.RELEASE)
            changes += "release ${build.version}: ${lines(changelog)}"
        }

        override fun withdraw(build: PublishedBuild) {
            builds[build.version] = build.copy(channel = PublishedBuild.ALPHA)
            changes += "withdraw ${build.version}"
        }

        private fun lines(changelog: String): String =
            changelog.lines().filter { it.startsWith("- ") }.joinToString(" ")
    }
}
