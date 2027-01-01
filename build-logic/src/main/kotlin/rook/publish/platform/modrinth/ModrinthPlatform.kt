package rook.publish.platform.modrinth

import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpRequest.BodyPublishers
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration
import org.gradle.api.GradleException
import org.gradle.api.logging.Logger
import rook.publish.BuildVersion
import rook.publish.NewBuild
import rook.publish.PublishedBuild
import rook.publish.platform.PublishPlatform

class ModrinthPlatform(
    private val api: String,
    private val token: String?,
    private val dryRun: Boolean,
    private val logger: Logger,
) : PublishPlatform {

    override val name = "Modrinth"

    override fun builds(): List<PublishedBuild> {
        val body =
            try {
                send(request("project/$PROJECT_ID/version?include_changelog=false").GET())
            } catch (failure: GradleException) {
                if (!dryRun) throw failure
                logger.lifecycle("Failed to read the builds on Modrinth: ${failure.message}")
                return emptyList()
            }
        return (JsonSlurper().parseText(body) as List<*>)
            .mapNotNull { published(it as Map<*, *>) }
            .sortedByDescending { it.version }
    }

    // https://docs.modrinth.com/api/operations/createversion
    override fun publish(build: NewBuild) {
        val version =
            mapOf(
                "project_id" to PROJECT_ID,
                "version_number" to build.version.toString(),
                "name" to "${build.version} (${build.shortCommit})",
                "version_type" to PublishedBuild.ALPHA,
                "changelog" to build.changelog,
                "game_versions" to build.minecraft,
                "loaders" to LOADERS,
                "dependencies" to emptyList<Any>(),
                "featured" to false,
                "file_parts" to listOf(JAR_PART),
                "primary_file" to JAR_PART,
            )
        if (dryRun) {
            logger.lifecycle("Would add ${build.jar.name} to Modrinth: $version")
            return
        }
        val form = MultipartForm().field("data", JsonOutput.toJson(version)).file(JAR_PART, build.jar)
        send(request("version").timeout(UPLOAD_TIMEOUT).header("Content-Type", form.contentType).POST(form.body()))
        logger.lifecycle("Added ${build.version} to Modrinth")
    }

    override fun release(build: PublishedBuild, changelog: String) {
        change(build, mapOf("version_type" to PublishedBuild.RELEASE, "changelog" to changelog))
    }

    override fun withdraw(build: PublishedBuild) {
        change(build, mapOf("version_type" to PublishedBuild.ALPHA))
    }

    private fun change(build: PublishedBuild, fields: Map<String, String>) {
        if (dryRun) {
            logger.lifecycle("Would change ${build.version} (${build.id}) on Modrinth: $fields")
            return
        }
        send(
            request("version/${build.id}")
                .header("Content-Type", "application/json")
                .method("PATCH", BodyPublishers.ofString(JsonOutput.toJson(fields)))
        )
        logger.lifecycle("Changed ${build.version} on Modrinth")
    }

    private fun published(json: Map<*, *>): PublishedBuild? {
        val version = BuildVersion.of(json["version_number"] as String) ?: return null
        val commit = COMMIT.find(json["name"] as String)?.groupValues?.get(1)
        return PublishedBuild(json["id"] as String, version, commit, json["version_type"] as String)
    }

    private fun request(path: String): HttpRequest.Builder =
        HttpRequest.newBuilder(URI.create("$api/$path"))
            .timeout(Duration.ofSeconds(30))
            .header("User-Agent", "Rook/build (https://rook.ac)")
            .apply { token?.let { header("Authorization", it) } }

    private fun send(request: HttpRequest.Builder): String {
        val response = HttpClient.newHttpClient().use { it.send(request.build(), BodyHandlers.ofString()) }
        if (response.statusCode() !in 200..299) {
            throw GradleException("Modrinth responded with ${response.statusCode()}: ${response.body().take(500)}")
        }
        return response.body()
    }

    companion object {
        const val API = "https://api.modrinth.com/v2"
        private const val PROJECT_ID = "voIo9fAV"
        private const val JAR_PART = "jar"
        private val LOADERS = listOf("paper", "folia")
        private val COMMIT = Regex("\\(([0-9a-f]{7,40})\\)")
        private val UPLOAD_TIMEOUT = Duration.ofMinutes(5)
    }
}
