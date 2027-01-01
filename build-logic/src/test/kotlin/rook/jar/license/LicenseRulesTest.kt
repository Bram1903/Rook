package rook.jar.license

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class LicenseRulesTest {

    @Test
    fun aJarWithALicenseForAllItsCodeIsRight() {
        assertThat(problems(API)).isEmpty()
    }

    @Test
    fun codeAndItsLicenseGoTogether() {
        assertThat(problems(API, "ac/rook/libs/other/Library.class"))
            .containsExactly("ac/rook/libs/other/ has no license in BundledCode")
        assertThat(problems()).containsExactly("ac/rook/api/ is declared but not in the jar")
    }

    @Test
    fun nothingOfOthersStandsAsRooksOwn() {
        assertThat(problems(API, "org/other/Library.class", "META-INF/NOTICE.txt", API))
            .containsExactly(
                "org/other/Library.class is outside ac/rook",
                "META-INF/NOTICE.txt is a license outside META-INF/licenses",
                "$API is in the jar 2 times",
            )
    }

    private fun problems(vararg classes: String): List<String> {
        val own = listOf("LICENSE", "LICENSE-ADDITIONAL.md", "META-INF/licenses/README.md")
        return LicenseRules(own + classes, setOf(BundledCode.ROOK_API)).problems()
    }

    private companion object {
        const val API = "ac/rook/api/RookApi.class"
    }
}
