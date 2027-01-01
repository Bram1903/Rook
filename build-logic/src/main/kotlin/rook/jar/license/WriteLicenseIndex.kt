package rook.jar.license

import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

@CacheableTask
abstract class WriteLicenseIndex : DefaultTask() {

    @get:Input abstract val code: SetProperty<BundledCode>

    @get:OutputFile abstract val index: RegularFileProperty

    @TaskAction
    fun write() {
        val code = code.get()
        val list = if (code.isEmpty()) "This jar bundles no such code." else table(code)
        index.get().asFile.writeText("$INTRODUCTION\n\n$list\n")
    }

    private fun table(code: Set<BundledCode>): String {
        val rows = code.map {
            val packageName = it.classes.trimEnd('/').replace('/', '.')
            "| `$packageName` | ${it.description} | ${it.license} | `${it.directory}/` |"
        }
        return (listOf("| Package | Code | License | Directory |", "|---|---|---|---|") + rows).joinToString("\n")
    }

    private companion object {
        val INTRODUCTION =
            """
            # Bundled code

            Rook is licensed under LICENSE and LICENSE-ADDITIONAL.md at the root of this jar. The code below is
            bundled with Rook, keeps its own license and is not covered by Rook's. Each directory here holds the
            license of the code under the package named beside it.
            """
                .trimIndent()
    }
}
