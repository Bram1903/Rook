/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.github;

import ac.rook.platform.PlatformBuilds;
import ac.rook.platform.PlatformException;
import ac.rook.platform.build.BuildVersion;
import ac.rook.platform.build.Channel;
import ac.rook.platform.build.PublishedBuild;
import ac.rook.platform.http.PlatformClient;
import com.sun.net.httpserver.HttpServer;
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
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class GitHubPlatformTest {

    private static final String LIST = "/releases/download/builds/builds.json";

    private final Map<String, String> files = new LinkedHashMap<>();
    private final PlatformClient client = new PlatformClient("test", Duration.ofSeconds(20));

    private Map<String, String> headers = Map.of();
    private int missing = 404;
    private HttpServer server;
    private PlatformBuilds builds;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String file = files.get(exchange.getRequestURI().getPath());
            byte[] body = file == null ? new byte[0] : file.getBytes(StandardCharsets.UTF_8);
            headers.forEach(exchange.getResponseHeaders()::add);
            exchange.sendResponseHeaders(file == null ? missing : 200, file == null ? -1 : body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        URI releases = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/releases/");
        builds = new PlatformBuilds(new GitHubPlatform(client, releases));
    }

    @AfterEach
    void stop() {
        client.close();
        server.stop(0);
    }

    @Test
    void theNewestIsTheHighestNumberTheChannelTakes() throws IOException {
        list(
                build("1.0.9", "release", "26.4"),
                build("1.0.10", "release", "26.4"),
                build("1.0.11", "alpha", "26.4"),
                build("1.0.12", "release", "26.3"),
                build("nightly", "release", "26.4"),
                build("1.0.13", "release", "26.4").replace("ab", ""),
                "null",
                "{}");

        assertThat(builds.newest(Channel.RELEASE, "26.4")).hasToString("1.0.10 (ac4def4)");
        assertThat(builds.newest(Channel.ALPHA, "26.4").version()).hasToString("1.0.11");
        assertThatThrownBy(() -> builds.newest(Channel.ALPHA, "26.2"))
                .hasMessage("no alpha build for Minecraft 26.2 on GitHub");
    }

    @Test
    void aBuildIsFoundByItsNumberAndDownloadedFromItsRelease() throws IOException {
        list(build("1.0.9", "alpha", "26.4"));
        files.put("/releases/download/v1.0.9/Rook-1.0.9.jar", "jar");

        PublishedBuild build = builds.withVersion(new BuildVersion(1, 0, 9));
        assertThat(build.page()).hasPath("/releases/tag/v1.0.9");
        try (InputStream jar = builds.download(build)) {
            assertThat(jar).hasContent("jar");
        }
        assertThatThrownBy(() -> builds.withVersion(new BuildVersion(1, 0, 8))).hasMessage("no build 1.0.8 on GitHub");
    }

    @Test
    void withoutAListRookIsNotThere() {
        assertThatThrownBy(() -> builds.newest(Channel.RELEASE, "26.4")).hasMessage("Rook was not found on GitHub");
    }

    @Test
    void aRateLimitHasItsDelayAndAnotherRefusalHasNone() {
        missing = 403;
        assertThat(delay()).isEmpty();
        headers = Map.of("Retry-After", "7");
        assertThat(delay()).contains(Duration.ofSeconds(7));
        long reset = Instant.now().plusSeconds(600).getEpochSecond();
        headers = Map.of("X-RateLimit-Remaining", "0", "X-RateLimit-Reset", Long.toString(reset));
        assertThat(delay().orElseThrow()).isBetween(Duration.ofSeconds(590), Duration.ofSeconds(600));
        missing = 429;
        headers = Map.of();
        assertThat(delay()).contains(Duration.ofMinutes(1));
    }

    private Optional<Duration> delay() {
        return catchThrowableOfType(PlatformException.class, () -> builds.newest(Channel.RELEASE, "26.4"))
                .retryDelay();
    }

    private void list(String... listed) {
        files.put(LIST, "[" + String.join(",", listed) + "]");
    }

    private static String build(String number, String channel, String minecraft) {
        return """
                {"version": "%s", "commit": "ac4def4", "channel": "%s", "minecraft": ["%s"],
                 "file": "Rook-%s.jar", "sha512": "%s"}
                """.formatted(number, channel, minecraft, number, "ab".repeat(64));
    }
}
