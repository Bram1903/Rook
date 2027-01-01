/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.platform.http;

import ac.rook.platform.PlatformException;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public final class PlatformClient implements AutoCloseable {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration RESPONSE_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration DOWNLOAD_TIMEOUT = Duration.ofSeconds(60);
    private static final long MAX_RESPONSE = 1 << 20;
    private static final long MAX_DOWNLOAD = 64 << 20;
    private static final int OK = 200;
    private static final int NOT_FOUND = 404;
    private static final int SERVER_ERROR = 500;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NORMAL)
            .executor(Executors.newVirtualThreadPerTaskExecutor())
            .build();
    private final String userAgent;
    private final long deadline;

    public PlatformClient(String userAgent, Duration total) {
        this.userAgent = userAgent;
        this.deadline = System.nanoTime() + total.toNanos();
    }

    public <T> Optional<T> get(URI address, Class<T> type, RateLimit limit) throws IOException {
        HttpResponse<String> response = send(address, RESPONSE_TIMEOUT, MAX_RESPONSE, BodyHandlers.ofString());
        if (response.statusCode() == NOT_FOUND) {
            return Optional.empty();
        }
        try {
            JsonElement json = JsonParser.parseString(bodyOf(response, limit));
            return json.isJsonNull() ? Optional.empty() : Optional.of(new Gson().fromJson(json, type));
        } catch (JsonParseException malformed) {
            throw PlatformException.permanent("invalid response from " + address.getHost());
        }
    }

    public InputStream download(URI address, RateLimit limit) throws IOException {
        return new ByteArrayInputStream(
                bodyOf(send(address, DOWNLOAD_TIMEOUT, MAX_DOWNLOAD, BodyHandlers.ofByteArray()), limit));
    }

    @Override
    public void close() {
        client.shutdownNow();
    }

    private <T> HttpResponse<T> send(URI address, Duration timeout, long maxSize, BodyHandler<T> body)
            throws IOException {
        HttpRequest request =
                HttpRequest.newBuilder(address).header("User-Agent", userAgent).build();
        CompletableFuture<HttpResponse<T>> sent = client.sendAsync(request, BodyHandlers.limiting(body, maxSize));
        try {
            return sent.get(Math.min(timeout.toNanos(), deadline - System.nanoTime()), TimeUnit.NANOSECONDS);
        } catch (InterruptedException interrupted) {
            sent.cancel(true);
            Thread.currentThread().interrupt();
            throw PlatformException.permanent("interrupted");
        } catch (TimeoutException late) {
            sent.cancel(true);
            throw PlatformException.temporary(address.getHost() + " timed out", Duration.ZERO);
        } catch (ExecutionException failure) {
            throw PlatformException.temporary("could not connect to " + address.getHost(), Duration.ZERO);
        }
    }

    private static <T> T bodyOf(HttpResponse<T> response, RateLimit limit) throws PlatformException {
        int status = response.statusCode();
        if (status == OK) {
            return response.body();
        }
        String message = response.uri().getHost() + " responded with " + status;
        if (limit.exceeded(status, response.headers())) {
            throw PlatformException.temporary(message, RetryDelay.rateLimited(limit, response.headers()));
        }
        throw status >= SERVER_ERROR
                ? PlatformException.temporary(message, RetryDelay.serverError(response.headers()))
                : PlatformException.permanent(message);
    }
}
