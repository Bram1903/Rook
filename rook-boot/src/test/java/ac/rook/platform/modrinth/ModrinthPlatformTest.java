/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.modrinth;

import ac.rook.platform.PlatformBuilds;
import ac.rook.platform.PlatformException;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;
import ac.rook.platform.http.PlatformClient;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModrinthPlatformTest {

    private static final String HASH = "ab".repeat(64);

    private HttpServer server;
    private String path = "";
    private String query = "";
    private int status = 200;
    private String body = "[]";
    private Map<String, String> headers = Map.of();
    private Duration timeout = Duration.ofSeconds(20);

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/v2/", exchange -> {
            path = exchange.getRequestURI().getPath();
            query = exchange.getRequestURI().getQuery();
            respond(exchange, body);
        });
        server.createContext("/files/", exchange -> respond(exchange, "jar"));
        server.createContext("/endless/", exchange -> {
            exchange.sendResponseHeaders(200, 0);
            exchange.getResponseBody().write(1);
            exchange.getResponseBody().flush();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void theNewestIsTheHighestNumberTheChannelTakes() throws IOException {
        body = "["
                + String.join(
                        ",",
                        version("1.0.9", "release", "26.4"),
                        version("1.0.10", "release", "26.4"),
                        version("1.0.11", "alpha", "26.4"),
                        version("1.0.12", "beta", "26.4"),
                        version("1.0.13", "release", "26.3"),
                        version("nightly", "release", "26.4"))
                + "]";

        assertThat(newest(Channel.RELEASE)).hasToString("1.0.10 (ac4def4)");
        assertThat(query)
                .isEqualTo("loaders=[\"paper\"]&game_versions=[\"26.4\"]&version_type=release&limit=10"
                        + "&include_changelog=false");
        assertThat(newest(Channel.ALPHA).version()).hasToString("1.0.11");
        assertThat(query).doesNotContain("version_type");
    }

    @Test
    void aBuildIsFoundByItsNumberAndDownloaded() throws IOException {
        body = version("1.0.9", "alpha", "26.4");
        BuildVersion version = new BuildVersion(1, 0, 9);
        try (PlatformClient client = client()) {
            PlatformBuilds builds = builds(client);
            PublishedBuild build = builds.withVersion(version);
            assertThat(path).isEqualTo("/v2/project/voIo9fAV/version/1.0.9");
            assertThat(build.file().sha512()).isEqualTo(HASH);
            assertThat(build.page()).hasToString("https://modrinth.com/plugin/rook/version/1.0.9");
            try (InputStream jar = builds.download(build)) {
                assertThat(jar).hasContent("jar");
            }
            assertThatThrownBy(() -> builds.withVersion(new BuildVersion(1, 0, 8)))
                    .hasMessage("no build 1.0.8 on Modrinth");
        }
    }

    @Test
    void aVersionWithoutASafeJarIsNoBuild() {
        for (String broken : new String[] {
            "{}",
            "null",
            version("1.0.9", "release", "26.4").replace("AB", ""),
            version("1.0.9", "release", "26.4").replace("/files/", "ftp://127.0.0.1/files/"),
            version("1.0.9", "release", "26.4").replace("/files/", "file:/files/"),
            version("1.0.9", "release", "26.4").replace("\"files\"", "\"none\"")
        }) {
            body = "[" + broken + "]";
            assertThatThrownBy(() -> newest(Channel.RELEASE))
                    .as(broken)
                    .hasMessage("no release build for Minecraft 26.4 on Modrinth");
        }
    }

    @Test
    void whatWillNotWorkAgainHasNoDelay() {
        assertFailure("no release build for Minecraft 26.4 on Modrinth", null);
        body = "<html>";
        assertFailure("invalid response from 127.0.0.1", null);
        body = "";
        assertFailure("Rook was not found on Modrinth", null);
        status = 403;
        assertFailure("127.0.0.1 responded with 403", null);
        status = 404;
        assertFailure("Rook was not found on Modrinth", null);
    }

    @Test
    void whatMayWorkAgainHasTheDelayModrinthGives() {
        status = 503;
        assertFailure("127.0.0.1 responded with 503", Duration.ZERO);
        status = 429;
        assertFailure("127.0.0.1 responded with 429", Duration.ofMinutes(1));
        headers = Map.of("Retry-After", "7");
        assertFailure("127.0.0.1 responded with 429", Duration.ofSeconds(7));
        headers = Map.of("X-Ratelimit-Reset", "3");
        assertFailure("127.0.0.1 responded with 429", Duration.ofSeconds(3));
        status = 503;
        headers = Map.of("Retry-After", "7");
        assertFailure("127.0.0.1 responded with 503", Duration.ofSeconds(7));
        server.stop(0);
        assertFailure("could not connect to 127.0.0.1", Duration.ZERO);
    }

    @Test
    void aResponseThatNeverEndsAndOneTooLargeFail() {
        timeout = Duration.ofMillis(300);
        body = "[" + version("1.0.9", "release", "26.4").replace("/files/", "/endless/") + "]";
        try (PlatformClient client = client()) {
            PlatformBuilds builds = builds(client);
            assertThatThrownBy(() -> builds.download(builds.newest(Channel.RELEASE, "26.4")))
                    .hasMessage("127.0.0.1 timed out");
        }
        timeout = Duration.ofSeconds(20);
        body = "[" + " ".repeat(2 << 20) + "]";
        assertFailure("could not connect to 127.0.0.1", Duration.ZERO);
    }

    private void assertFailure(String message, Duration delay) {
        assertThatThrownBy(() -> newest(Channel.RELEASE))
                .hasMessage(message)
                .asInstanceOf(InstanceOfAssertFactories.type(PlatformException.class))
                .extracting(failure -> failure.retryDelay().orElse(null))
                .isEqualTo(delay);
    }

    private PublishedBuild newest(Channel channel) throws IOException {
        try (PlatformClient client = client()) {
            return builds(client).newest(channel, "26.4");
        }
    }

    private PlatformClient client() {
        return new PlatformClient("test", timeout);
    }

    private PlatformBuilds builds(PlatformClient client) {
        URI api = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v2/");
        return new PlatformBuilds(new ModrinthPlatform(client, api));
    }

    private void respond(HttpExchange exchange, String text) throws IOException {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        headers.forEach(exchange.getResponseHeaders()::add);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static String version(String number, String type, String minecraft) {
        return """
                {"name": "%s (ac4def4)", "version_number": "%s", "version_type": "%s", "game_versions": ["%s"],
                 "loaders": ["paper", "folia"],
                 "files": [{"url": "/files/sources", "primary": false, "hashes": {"sha512": "00"}},
                           {"url": "/files/jar", "primary": true, "hashes": {"sha512": "%s"}}]}
                """.formatted(number, number, type, minecraft, HASH.toUpperCase(Locale.ROOT));
    }
}
