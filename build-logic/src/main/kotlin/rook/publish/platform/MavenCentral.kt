package rook.publish.platform

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse.BodyHandlers
import java.time.Duration
import org.gradle.api.GradleException

class MavenCentral(private val address: String) {

    fun versions(group: String, name: String): List<String> {
        val metadata = "$address/${group.replace('.', '/')}/$name/maven-metadata.xml"
        val request = HttpRequest.newBuilder(URI.create(metadata)).timeout(Duration.ofSeconds(30)).build()
        val response = HttpClient.newHttpClient().use { it.send(request, BodyHandlers.ofString()) }
        return when (response.statusCode()) {
            200 -> VERSION.findAll(response.body()).map { it.groupValues[1] }.toList()
            404 -> emptyList()
            else -> throw GradleException("$metadata responded with ${response.statusCode()}")
        }
    }

    companion object {
        const val ADDRESS = "https://repo1.maven.org/maven2"

        private val VERSION = Regex("<version>([^<]+)</version>")
    }
}
