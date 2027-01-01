package rook.publish

import java.io.File

data class NewBuild(
    val version: BuildVersion,
    val commit: String,
    val minecraft: List<String>,
    val changelog: String,
    val jar: File,
) {

    val shortCommit: String
        get() = commit.take(7)
}
