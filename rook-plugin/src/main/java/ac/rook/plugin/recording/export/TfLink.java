/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.export;

import ac.rook.core.BuildInfo;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

// https://tmpfile.link/terms, which takes files without an account
public record TfLink(URI address, Duration timeout) implements UploadService {

    private static final URI ADDRESS = URI.create("https://tmpfile.link/api/upload");
    private static final long MAX_MEGABYTES = 100;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration UPLOAD_TIMEOUT = Duration.ofMinutes(10);
    private static final int OK = 200;
    private static final int MAX_RESPONSE = 64 << 10;

    public TfLink() {
        this(ADDRESS, UPLOAD_TIMEOUT);
    }

    @Override
    public URI upload(Path file) throws IOException, InterruptedException {
        if (Files.size(file) > MAX_MEGABYTES * 1_000_000) {
            throw new IOException("it is larger than " + MAX_MEGABYTES + " MB");
        }
        String boundary = UUID.randomUUID().toString();
        HttpRequest request = HttpRequest.newBuilder(address)
                .header("User-Agent", "Rook/" + BuildInfo.VERSION)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(form(boundary, file))
                .build();
        HttpResponse<String> response = send(request);
        if (response.statusCode() != OK) {
            throw new IOException("the upload service sent " + response.statusCode());
        }
        return link(response.body());
    }

    // the timeout of a request does not count the body of its response
    private HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
        HttpClient client =
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
        try {
            return client.sendAsync(request, BodyHandlers.limiting(BodyHandlers.ofString(), MAX_RESPONSE))
                    .get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException slow) {
            throw new IOException("the upload took longer than " + timeout.toMinutes() + " minutes");
        } catch (ExecutionException failure) {
            throw failure.getCause() instanceof IOException cause ? cause : new IOException(failure.getCause());
        } finally {
            client.shutdownNow();
        }
    }

    // read from the disk as it is sent
    private static BodyPublisher form(String boundary, Path file) throws FileNotFoundException {
        String head = """
                --%s
                Content-Disposition: form-data; name="file"; filename="%s"
                Content-Type: application/octet-stream

                """.replace("\n", "\r\n").formatted(boundary, file.getFileName());
        return BodyPublishers.concat(
                BodyPublishers.ofString(head),
                BodyPublishers.ofFile(file),
                BodyPublishers.ofString("\r\n--" + boundary + "--\r\n"));
    }

    private static URI link(String response) throws IOException {
        try {
            URI link = URI.create(JsonParser.parseString(response)
                    .getAsJsonObject()
                    .get("downloadLinkEncoded")
                    .getAsString());
            if ("https".equals(link.getScheme())) {
                return link;
            }
        } catch (JsonParseException | IllegalArgumentException | IllegalStateException | NullPointerException _) {
            // as one that is not https
        }
        throw new IOException("the upload service did not return a link");
    }
}
