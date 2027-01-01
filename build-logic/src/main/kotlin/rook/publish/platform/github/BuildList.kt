package rook.publish.platform.github

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.io.File
import java.security.MessageDigest
import java.util.HexFormat
import rook.publish.BuildVersion
import rook.publish.NewBuild
import rook.publish.PublishedBuild

internal class BuildList private constructor(private val entries: List<Map<*, *>>) {

    fun builds(): List<PublishedBuild> =
        entries
            .map { PublishedBuild("v${version(it)}", version(it), it["commit"] as String, it["channel"] as String) }
            .sortedByDescending { it.version }

    fun with(build: NewBuild): BuildList {
        val entry =
            mapOf(
                "version" to build.version.toString(),
                "commit" to build.shortCommit,
                "channel" to PublishedBuild.ALPHA,
                "minecraft" to build.minecraft,
                "file" to build.jar.name,
                "sha512" to sha512(build.jar),
            )
        return BuildList((listOf(entry) + entries).take(MAX_BUILDS))
    }

    fun withChannel(version: BuildVersion, channel: String): BuildList =
        BuildList(entries.map { if (version(it) == version) it + ("channel" to channel) else it })

    fun json(): String = JsonOutput.toJson(entries)

    companion object {

        // a server reads at most 1 MiB of it
        private const val MAX_BUILDS = 1000

        fun of(json: String): BuildList = BuildList((JsonSlurper().parseText(json) as List<*>).map { it as Map<*, *> })

        private fun version(entry: Map<*, *>): BuildVersion = BuildVersion.of(entry["version"] as String)!!

        private fun sha512(jar: File): String =
            HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(jar.readBytes()))
    }
}
