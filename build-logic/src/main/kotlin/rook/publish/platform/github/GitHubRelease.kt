package rook.publish.platform.github

data class GitHubRelease(
    val tag: String,
    val title: String,
    val notes: String,
    val target: String,
    val preRelease: Boolean,
)
