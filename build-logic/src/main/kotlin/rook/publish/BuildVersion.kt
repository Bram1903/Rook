package rook.publish

data class BuildVersion(val major: Int, val minor: Int, val commits: Int) : Comparable<BuildVersion> {

    override fun compareTo(other: BuildVersion): Int =
        compareValuesBy(this, other, BuildVersion::major, BuildVersion::minor, BuildVersion::commits)

    override fun toString(): String = "$major.$minor.$commits"

    companion object {

        private val FORMAT = Regex("(\\d{1,9})\\.(\\d{1,9})\\.(\\d{1,9})")

        fun of(version: String): BuildVersion? =
            FORMAT.matchEntire(version)?.destructured?.let { (major, minor, commits) ->
                BuildVersion(major.toInt(), minor.toInt(), commits.toInt())
            }
    }
}
