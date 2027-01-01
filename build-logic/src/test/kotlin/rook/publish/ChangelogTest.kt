package rook.publish

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class ChangelogTest {

    @Test
    fun groupsTheCommitsInFixesAdditionsAndTheRest() {
        val subjects =
            listOf(
                "feat(plugin)!: alert staff of a newer build",
                "docs: describe the loader",
                "fix(core): resolve two false flags",
                "fix: keep a block until its ack",
                "Update the wrapper",
            )
        assertThat(Changelog.of(subjects))
            .isEqualTo(
                """
                ### Fixes

                - Resolve two false flags
                - Keep a block until its ack

                ### Additions

                - Alert staff of a newer build

                ### Other changes

                - Describe the loader
                - Update the wrapper
                """
                    .trimIndent()
            )
        assertThat(Changelog.of(emptyList())).isEqualTo("No changes.")
    }
}
