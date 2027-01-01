/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.storage.object.s3.request;

import ac.rook.plugin.storage.config.S3Config;
import ac.rook.plugin.storage.failure.StorageException;
import ac.rook.plugin.storage.failure.StorageFailure;
import ac.rook.plugin.storage.object.TransferTimeout;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublisher;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.BodyHandlers;
import java.net.http.HttpResponse.BodySubscribers;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.time.InstantSource;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

// sends signed requests
public final class S3Client {

    private static final int OK = 200;
    // a list has at most a thousand files, and no server is worth more memory
    private static final int MAX_BODY = 4 << 20;
    private static final BodyHandler<byte[]> IN_MEMORY = BodyHandlers.limiting(BodyHandlers.ofByteArray(), MAX_BODY);
    private static final OpenOption[] REPLACE = {
        StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING
    };
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    private final S3Address address;
    private final S3Signature signature;
    // HTTP/2 without encryption is not something every compatible server has
    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    // fails where the endpoint is no address
    public S3Client(S3Config config) {
        this.address = S3Address.of(config);
        this.signature = new S3Signature(config, InstantSource.system());
    }

    // one page, the first where the token is empty
    public HttpResponse<byte[]> list(String prefix, boolean foldersOnly, String token) throws IOException {
        URI page = address.list(prefix, foldersOnly, token);
        return send(S3Request.get(page, Map.of(), 0), IN_MEMORY);
    }

    // the file goes to the target, and an error to the body
    public HttpResponse<byte[]> download(String key, Path target, long maxBytes) throws IOException {
        BodyHandler<byte[]> body = info -> info.statusCode() == OK
                ? BodySubscribers.mapping(
                        BodySubscribers.limiting(BodySubscribers.ofFile(target, REPLACE), maxBytes), _ -> new byte[0])
                : IN_MEMORY.apply(info);
        return send(S3Request.get(address.object(key), Map.of(), maxBytes), body);
    }

    public HttpResponse<byte[]> part(String key, long from, int count) throws IOException {
        Map<String, String> range = Map.of("range", "bytes=" + from + "-" + (from + count - 1));
        return send(S3Request.get(address.object(key), range, count), IN_MEMORY);
    }

    // the server compares what it got with the checksum
    public HttpResponse<byte[]> put(String key, BodyPublisher content, String sha256) throws IOException {
        return send(S3Request.put(address.object(key), content, sha256), IN_MEMORY);
    }

    public HttpResponse<byte[]> delete(String key) throws IOException {
        return send(S3Request.delete(address.object(key)), IN_MEMORY);
    }

    private <T> HttpResponse<T> send(S3Request request, BodyHandler<T> body) throws IOException {
        Duration timeout = TransferTimeout.of(request.bytes());
        CompletableFuture<HttpResponse<T>> response = client.sendAsync(signed(request), body);
        try {
            return response.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException slow) {
            throw new StorageException(StorageFailure.UNREACHABLE, "no response in " + timeout.toSeconds() + " s");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new StorageException(StorageFailure.UNREACHABLE, "stopped");
        } catch (ExecutionException failure) {
            throw switch (failure.getCause()) {
                case ConnectException _ ->
                    new StorageException(
                            StorageFailure.UNREACHABLE,
                            "no connection to " + request.uri().getAuthority());
                case IOException cause -> cause;
                case Throwable cause -> new IOException(cause);
            };
        } finally {
            response.cancel(true);
        }
    }

    private HttpRequest signed(S3Request request) {
        HttpRequest.Builder signed = HttpRequest.newBuilder(request.uri()).method(request.method(), request.content());
        signature
                .headers(request.method(), request.uri(), request.headers(), request.sha256())
                .forEach(signed::header);
        return signed.build();
    }
}
