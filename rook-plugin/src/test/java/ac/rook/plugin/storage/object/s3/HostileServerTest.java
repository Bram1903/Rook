/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3;

import ac.rook.plugin.storage.config.S3Config;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIOException;

// a server that sends whatever it likes
class HostileServerTest {

    private static final int OK = 200;
    private static final int PART = 206;

    private final AtomicInteger requests = new AtomicInteger();

    @TempDir
    Path folder;

    private HttpServer server;
    private S3Objects objects;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
        objects = new S3Objects(new S3Config(
                "http://127.0.0.1:" + server.getAddress().getPort(), "us-east-1", "rook", "rook/", "access", "secret"));
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void aListWithoutAnEndEnds() {
        sends(OK, Map.of(), """
                <ListBucketResult><IsTruncated>true</IsTruncated>
                <NextContinuationToken>again</NextContinuationToken></ListBucketResult>
                """.getBytes(StandardCharsets.UTF_8));

        assertThatIOException().isThrownBy(() -> objects.folders("names/")).withMessageContaining("endless list");
        assertThat(requests).hasValue(10_000);
    }

    @Test
    void aLargeResponseIsNotTakenIntoMemory() {
        sends(OK, Map.of(), new byte[5 << 20]);

        assertThatIOException().isThrownBy(() -> objects.get("details"));
        assertThatIOException().isThrownBy(() -> objects.list("names/", _ -> true));
    }

    @Test
    void aDownloadStopsAtTheSizeOfTheRecording() {
        sends(OK, Map.of(), new byte[1000]);

        assertThatIOException().isThrownBy(() -> objects.load("recording", folder.resolve("loaded"), 999));
    }

    @Test
    void aSizeThatIsNoNumberIsAFailureLikeAnyOther() {
        sends(PART, Map.of("Content-Range", "bytes 0-9/*"), new byte[10]);

        assertThatIOException().isThrownBy(() -> objects.open("recording"));
    }

    private void sends(int status, Map<String, String> headers, byte[] body) {
        server.createContext("/", exchange -> {
            requests.incrementAndGet();
            headers.forEach(exchange.getResponseHeaders()::add);
            exchange.sendResponseHeaders(status, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
    }
}
