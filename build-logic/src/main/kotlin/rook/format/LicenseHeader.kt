package rook.format

import org.gradle.api.Project

enum class LicenseHeader(terms: String) {
    ROOK(
        """
        Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
        LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
        """
    ),
    MIT(
        """
        Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
        """
    );

    val text: String =
        listOf("Copyright (c) \$YEAR Bram", "", *terms.trimIndent().trim().lines().toTypedArray()).joinToString(
            separator = "\n",
            prefix = "/*\n",
            postfix = "\n */",
        ) {
            " * $it".trimEnd()
        }

    companion object {

        const val JAVA = "(package |import |module )"

        /**
         * Where it ends in a package-info or module-info, whose javadoc and annotations stand above the declaration.
         */
        const val INFO = "(package |import |module |open module |/\\*\\*|@)"

        /** Spotless's java step leaves these out, so they get a plain format of their own. */
        val INFO_FILES = listOf("src/**/package-info.java", "src/**/module-info.java")

        /** Null for a build that borrows these conventions, such as the data generator, which is never shipped. */
        fun of(project: Project): LicenseHeader? =
            when {
                project.rootProject.name != "Rook" -> null
                project.path == ":rook-api" -> MIT
                else -> ROOK
            }
    }
}
