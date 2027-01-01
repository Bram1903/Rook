package rook.jar.license

enum class BundledCode(val description: String, val license: String, val classes: String, val source: String) {
    ROOK_API("Rook's API, rook-api", "MIT", "ac/rook/api/", "rook-api/LICENSE"),
    BSTATS("bStats, org.bstats", "MIT", "ac/rook/libs/bstats/", "build-logic/licenses/bstats");

    val directory: String = name.lowercase().replace('_', '-')

    companion object {

        const val LICENSES = "META-INF/licenses"

        val ROOK_LICENSES = listOf("LICENSE", "LICENSE-ADDITIONAL.md")
    }
}
