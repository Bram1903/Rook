package rook.publish.platform.modrinth

import java.io.File
import java.net.http.HttpRequest.BodyPublisher
import java.net.http.HttpRequest.BodyPublishers
import java.util.UUID

internal class MultipartForm {

    private val boundary = UUID.randomUUID().toString()
    private val parts = mutableListOf<BodyPublisher>()

    val contentType: String
        get() = "multipart/form-data; boundary=$boundary"

    fun field(name: String, json: String): MultipartForm =
        part("name=\"$name\"", "application/json", BodyPublishers.ofString(json))

    fun file(name: String, jar: File): MultipartForm =
        part(
            "name=\"$name\"; filename=\"${jar.name}\"",
            "application/java-archive",
            BodyPublishers.ofFile(jar.toPath()),
        )

    fun body(): BodyPublisher =
        BodyPublishers.concat(*parts.toTypedArray(), BodyPublishers.ofString("--$boundary--\r\n"))

    private fun part(disposition: String, type: String, content: BodyPublisher): MultipartForm = apply {
        parts +=
            BodyPublishers.ofString(
                "--$boundary\r\nContent-Disposition: form-data; $disposition\r\nContent-Type: $type\r\n\r\n"
            )
        parts += content
        parts += BodyPublishers.ofString("\r\n")
    }
}
