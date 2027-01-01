package rook.publish

import java.nio.file.Path
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import rook.version.GitRepository
import rook.version.GitVersion
import rook.version.TestRepository

class PublishRulesTest {

    @TempDir lateinit var folder: Path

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
    fun aHigherNumberOnMainIsPublished() {
        assertThat(problem()).isNull()
        assertThat(problem(published("1.0.0"))).isNull()
    }

    @Test
    fun aNumberThatIsNotHigherIsNot() {
        assertThat(problem(published("1.0.1"))).isEqualTo("1.0.1 is not newer than 1.0.1 on Modrinth")
        assertThat(problem(published("1.0.0"), published("1.0.10"))).contains("not newer than 1.0.10")
    }

    @Test
    fun aDevelopmentBuildIsNot() {
        clone.root.resolve("new.txt").writeText("new")
        assertThat(problem()).isEqualTo("1.0.1-dev is a development build")
    }

    @Test
    fun aCommitThatIsNotOnMainIsNot() {
        clone.commit("fix: b")
        assertThat(problem()).endsWith("is not on origin/main")
    }

    @Test
    fun theChangelogHasWhatCameAfterACommit() {
        val changelog = Changelog(GitRepository(main.root))
        val first = main.git("rev-parse", "HEAD")
        main.commit("fix: b")
        main.commit("feat: c")
        assertThat(changelog.between(first.take(7), "HEAD")).isEqualTo("### Fixes\n\n- B\n\n### Additions\n\n- C")
        assertThat(changelog.between(null, "HEAD")).isEqualTo("### Additions\n\n- C")
        assertThat(changelog.between("0123456", "HEAD")).isEqualTo("### Additions\n\n- C")
    }

    private fun problem(vararg published: PublishedBuild): String? =
        PublishRules.problem(
            GitVersion.of(clone.root, "1.0"),
            GitRepository(clone.root),
            published.toList(),
            "Modrinth",
        )

    private fun published(number: String) = PublishedBuild("id", BuildVersion.of(number)!!, null, "alpha")
}
