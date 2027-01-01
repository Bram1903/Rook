package rook.version

import java.io.File
import java.nio.file.Path
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class GitVersionTest {

    @TempDir lateinit var folder: Path

    private lateinit var repository: TestRepository
    private val root: File
        get() = repository.root

    @BeforeEach
    fun start() {
        repository = TestRepository(folder.resolve("repository").toFile())
        repository.raise("1.0")
    }

    @Test
    fun countsTheCommitsSinceTheLineChanged() {
        assertThat(version()).isEqualTo("1.0.0")
        repository.commit("a")
        repository.commit("b")
        root.resolve("gradle.properties").appendText("apiVersion=1.0.0\n")
        repository.commit("c")
        assertThat(version()).isEqualTo("1.0.3")

        repository.raise("1.1")
        assertThat(version("1.1")).isEqualTo("1.1.0")
        repository.commit("d")
        assertThat(version("1.1")).isEqualTo("1.1.1")
    }

    @Test
    fun countsEveryCommitOfAMerge() {
        repository.commit("a")
        repository.git("checkout", "-b", "side")
        repository.commit("b")
        repository.commit("c")
        repository.git("checkout", "main")
        repository.commit("d")
        repository.git("merge", "--no-ff", "-m", "merge", "side")
        assertThat(version()).isEqualTo("1.0.5")
    }

    @Test
    fun aLineRaisedOnAMergedBranchStartsAtThatBranch() {
        repository.commit("a")
        repository.git("checkout", "-b", "side")
        repository.raise("1.1")
        repository.commit("b")
        repository.git("checkout", "main")
        repository.git("merge", "--no-ff", "-m", "merge", "side")
        assertThat(version("1.1")).isEqualTo("1.1.2")
    }

    @Test
    fun countsNoHistoryGraftedOnInOneClone() {
        repository.commit("a")
        val earlier = repository.git("rev-parse", "HEAD")
        repository.git("checkout", "--orphan", "public")
        repository.git("commit", "-m", "public")
        repository.git("replace", "--graft", "HEAD", earlier)
        assertThat(version()).isEqualTo("1.0.0")
    }

    @Test
    fun namesTheCommit() {
        val build = GitVersion.of(root, "1.0")
        assertThat(build.commit).isEqualTo(repository.git("rev-parse", "HEAD")).hasSize(40)
        assertThat(build.commitTime).isEqualTo(repository.git("log", "-1", "--format=%ct").toLong())
        assertThat(build.modified).isFalse()
    }

    @Test
    fun uncommittedAndNewFilesAreADevelopmentBuild() {
        repository.commit("a")
        root.resolve("new.txt").writeText("new")
        assertThat(version()).isEqualTo("1.0.1-dev")
        root.resolve("new.txt").delete()
        assertThat(version()).isEqualTo("1.0.1")
        root.resolve("a").writeText("changed")
        assertThat(version()).isEqualTo("1.0.1-dev")
    }

    @Test
    fun aCloneWithoutItsHistoryIsADevelopmentBuild() {
        repository.commit("a")
        repository.commit("b")
        val clone = folder.resolve("clone").toFile()
        repository.git("clone", "--depth=1", "file://${root.path}", clone.path)
        assertThat(GitVersion.of(clone, "1.0")).hasToString("1.0.0-dev")
        assertThat(GitVersion.of(clone, "1.0").commit).isEqualTo(repository.git("rev-parse", "HEAD"))
    }

    @Test
    fun withoutGitIsADevelopmentBuildAlsoInsideAnotherRepository() {
        val sources = root.resolve("sources").apply { mkdirs() }
        assertThat(GitVersion.of(sources, "1.0")).isEqualTo(GitVersion("1.0", 0, "unknown", 0, true))
        assertThat(GitVersion.of(sources, "1.0")).hasToString("1.0.0-dev")
    }

    @Test
    fun theBaseIsTwoNumbers() {
        assertThatThrownBy { GitVersion.of(root, "1.0.0-SNAPSHOT") }.hasMessageContaining("1.0.0-SNAPSHOT")
    }

    private fun version(base: String = "1.0"): String = GitVersion.of(root, base).toString()
}
