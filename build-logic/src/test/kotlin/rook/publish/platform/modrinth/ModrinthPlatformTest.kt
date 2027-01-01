package rook.publish.platform.modrinth

import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import java.nio.file.Path
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.logging.Logging
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import rook.publish.BuildVersion
import rook.publish.NewBuild
import rook.publish.PublishedBuild

class ModrinthPlatformTest {

    private lateinit var server: HttpServer
    private lateinit var platform: ModrinthPlatform
    private var request = ""
    private var status = 200
    private var body = ""

    @BeforeEach
    fun start() {
        server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        server.createContext("/") { exchange ->
            val sent = exchange.requestBody.bufferedReader().readText()
            request =
                "${exchange.requestMethod} ${exchange.requestURI} ${exchange.requestHeaders.getFirst("Authorization")} $sent"
            exchange.sendResponseHeaders(status, 0)
            exchange.responseBody.use { it.write(body.toByteArray()) }
        }
        server.start()
        platform =
            ModrinthPlatform("http://127.0.0.1:${server.address.port}/v2", "token", false, Logging.getLogger("test"))
    }

    @AfterEach
    fun stop() {
        server.stop(0)
    }

    @Test
    fun hasTheBuildsByNumber() {
        body =
            """
            [{"id": "a", "version_number": "1.0.9", "name": "1.0.9 (ac4def4)", "version_type": "release"},
             {"id": "b", "version_number": "1.0.10", "name": "1.0.10", "version_type": "alpha"},
             {"id": "c", "version_number": "test", "name": "test", "version_type": "alpha"}]
            """
                .trimIndent()
        assertThat(platform.builds())
            .containsExactly(
                PublishedBuild("b", BuildVersion(1, 0, 10), null, "alpha"),
                PublishedBuild("a", BuildVersion(1, 0, 9), "ac4def4", "release"),
            )
        assertThat(request).isEqualTo("GET /v2/project/voIo9fAV/version?include_changelog=false token ")
    }

    @Test
    fun addsABuildWithItsJar(@TempDir folder: Path) {
        val jar = folder.resolve("Rook-1.0.9.jar").toFile().apply { writeText("content") }
        platform.publish(NewBuild(BuildVersion(1, 0, 9), "ac4def4ac4", listOf("26.4"), "notes", jar))
        assertThat(request)
            .startsWith("POST /v2/version token --")
            .contains("Content-Disposition: form-data; name=\"data\"\r\nContent-Type: application/json\r\n\r\n{")
            .contains("\"version_number\":\"1.0.9\",\"name\":\"1.0.9 (ac4def4)\",\"version_type\":\"alpha\"")
            .contains("\"file_parts\":[\"jar\"]", "\"game_versions\":[\"26.4\"]")
            .contains("name=\"jar\"; filename=\"Rook-1.0.9.jar\"", "\r\n\r\ncontent\r\n--")
            .endsWith("--\r\n")
    }

    @Test
    fun changesOnlyWhatIsNamed() {
        val build = PublishedBuild("a", BuildVersion(1, 0, 9), null, "release")
        platform.withdraw(build)
        assertThat(request).isEqualTo("PATCH /v2/version/a token {\"version_type\":\"alpha\"}")
    }

    @Test
    fun aFailureHasItsCause() {
        status = 401
        body = "wrong token"
        assertThatThrownBy { platform.builds() }.hasMessage("Modrinth responded with 401: wrong token")
    }
}
