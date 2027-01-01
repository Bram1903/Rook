package rook.publish

data class PublishedBuild(val id: String, val version: BuildVersion, val commit: String?, val channel: String) {

    val released: Boolean
        get() = channel == RELEASE

    companion object {
        const val RELEASE = "release"
        const val ALPHA = "alpha"
    }
}
