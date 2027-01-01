/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.export;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

class TfLinkTest {

    private static final String LINK = "https://files.test/public/abc/Steve.rook";

    @TempDir
    Path folder;

    private HttpServer server;
    private TfLink uploads;
    private Path file;
    private int status = 200;
    private String response = "{\"fileName\":\"Steve.rook\",\"downloadLinkEncoded\":\"" + LINK + "\"}";
    private String received = "";
    private volatile boolean stalls;

    @BeforeEach
    void start() throws IOException {
        file = Files.writeString(folder.resolve("Steve.rook"), "recorded");
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            received = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] body = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, body.length);
            if (stalls) {
                exchange.getResponseBody().flush();
                return;
            }
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        uploads = uploads(Duration.ofSeconds(30));
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsTheFileAndReturnsItsLink() throws Exception {
        assertThat(uploads.upload(file)).isEqualTo(URI.create(LINK));

        assertThat(received)
                .contains("name=\"file\"; filename=\"Steve.rook\"\r\n")
                .contains("\r\n\r\nrecorded\r\n--");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{}", "[]", "<html>", "{\"downloadLinkEncoded\":\"javascript:alert(1)\"}"})
    void aResponseWithoutALinkFails(String without) {
        response = without;

        assertThatIOException().isThrownBy(() -> uploads.upload(file)).withMessageContaining("did not return a link");
    }

    @Test
    void anErrorAndAFileThatIsTooLargeFail() throws IOException {
        status = 503;
        assertThatIOException().isThrownBy(() -> uploads.upload(file)).withMessageContaining("503");

        received = "";
        try (RandomAccessFile large = new RandomAccessFile(file.toFile(), "rw")) {
            large.setLength(100_000_001);
        }
        assertThatIOException().isThrownBy(() -> uploads.upload(file)).withMessageContaining("100 MB");
        assertThat(received).isEmpty();
    }

    @Test
    void aResponseThatNeverEndsFails() {
        stalls = true;

        assertThatIOException()
                .isThrownBy(() -> uploads(Duration.ofMillis(500)).upload(file))
                .withMessageContaining("longer than");
    }

    private TfLink uploads(Duration timeout) {
        return new TfLink(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/"), timeout);
    }
}
