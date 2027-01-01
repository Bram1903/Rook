package rook.publish

import java.nio.file.Path
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import rook.version.GitRepository
import rook.version.TestRepository

class ApiReleaseTest {

    @TempDir lateinit var folder: Path

    private lateinit var clone: TestRepository

    @BeforeEach
    fun clone() {
        val main = TestRepository(folder.resolve("main").toFile())
        main.raise("1.0")
        main.git("clone", main.root.path, folder.resolve("clone").toString())
        clone = TestRepository(folder.resolve("clone").toFile())
    }

    @Test
    fun theFirstAndANewerVersionAreReleased() {
        assertThat(problems("1.0.0", "")).isEmpty()
        assertThat(problems("1.1.0", "1.0.10", "1.0.0", "1.0.10", "1.0.9")).isEmpty()
    }

    @Test
    fun aVersionOnCentralOrASnapshotIsNot() {
        assertThat(problems("1.0.0", "1.0.0", "1.0.0")).singleElement().asString().contains("not newer than 1.0.0")
        assertThat(problems("1.0.9", "1.0.10", "1.0.10")).singleElement().asString().contains("not newer than 1.0.10")
        assertThat(problems("1.1.0-SNAPSHOT", "")).singleElement().asString().contains("not a release")
    }

    @Test
    fun aComparisonWithAnotherVersionThanTheNewestIsNot() {
        assertThat(problems("1.1.0", "", "1.0.0")).singleElement().asString().contains("apiReleased is ''")
        assertThat(problems("1.1.0", "1.0.0")).singleElement().asString().contains("apiReleased is '1.0.0'")
    }

    @Test
    fun aWorkflowReleasesNone() {
        assertThat(problems("1.0.0", "", workflow = true)).singleElement().asString().contains("never by a workflow")
    }

    @Test
    fun whatIsNotOnMainIsNot() {
        clone.commit("feat: a")
        assertThat(problems("1.0.0", "")).singleElement().asString().endsWith("is not on origin/main")
        clone.git("push", "origin", "HEAD:refs/heads/other")
        clone.git("reset", "--hard", "origin/main")
        clone.root.resolve("new.txt").writeText("new")
        assertThat(problems("1.0.0", "")).containsExactly("There are uncommitted changes")
    }

    private fun problems(
        version: String,
        compared: String,
        vararg onCentral: String,
        workflow: Boolean = false,
    ): List<String> = ApiRelease.problems(version, compared, onCentral.toList(), GitRepository(clone.root), workflow)
}
