package rook.jar.license

class LicenseRules(private val entries: List<String>, private val code: Set<BundledCode>) {

    fun problems(): List<String> = undeclared() + absent() + missing() + outside() + stray() + duplicates()

    private fun undeclared(): List<String> =
        (bundled() - code.map { it.classes }.toSet()).map { "$it has no license in BundledCode" }

    private fun absent(): List<String> =
        code.map { it.classes }.filter { it !in bundled() }.map { "$it is declared but not in the jar" }

    private fun missing(): List<String> =
        (BundledCode.ROOK_LICENSES + "${BundledCode.LICENSES}/README.md")
            .filter { it !in entries }
            .map { "$it is missing" }

    private fun outside(): List<String> =
        entries.filter { it.endsWith(".class") && !it.startsWith("ac/rook/") }.map { "$it is outside ac/rook" }

    private fun stray(): List<String> =
        entries
            .filter { it !in BundledCode.ROOK_LICENSES && !it.startsWith("${BundledCode.LICENSES}/") }
            .filter { LICENSE_FILE.matches(it.substringAfterLast('/')) }
            .map { "$it is a license outside ${BundledCode.LICENSES}" }

    private fun duplicates(): List<String> =
        entries
            .filterNot { it.endsWith('/') }
            .groupingBy { it }
            .eachCount()
            .filterValues { it > 1 }
            .map { (entry, count) -> "$entry is in the jar $count times" }

    private fun bundled(): Set<String> =
        entries
            .mapNotNull { entry ->
                val api = BundledCode.ROOK_API.classes.takeIf(entry::startsWith)
                api ?: LIBRARY.find(entry)?.value
            }
            .toSet()

    private companion object {
        val LIBRARY = Regex("^ac/rook/libs/[^/]+/")
        val LICENSE_FILE = Regex("(licen[cs]e|notice|copying)([.-].*)?", RegexOption.IGNORE_CASE)
    }
}
