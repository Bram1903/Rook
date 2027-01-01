/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.loader.runtime;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

import static java.nio.charset.StandardCharsets.UTF_8;

// responds as Modrinth does, for the builds it is given
final class ModrinthServer implements AutoCloseable {

    record Failure(int status, String retryAfter) {}

    private final HttpServer server;
    private final Map<String, byte[]> builds = new LinkedHashMap<>();
    final Deque<Failure> failures = new ArrayDeque<>();
    String hash = "";
    boolean halfDownloads;
    int lists;
    int downloads;

    ModrinthServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/v2/", this::list);
        server.createContext("/files/", this::download);
        server.start();
    }

    URI api() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v2/");
    }

    void publish(String number, byte[] jar) {
        builds.put(number, jar);
    }

    void withdraw(String number) {
        builds.remove(number);
    }

    @Override
    public void close() {
        server.stop(0);
    }

    private void list(HttpExchange exchange) throws IOException {
        lists++;
        String path = exchange.getRequestURI().getPath();
        String number = path.substring(path.lastIndexOf('/') + 1);
        if (!failures.isEmpty()) {
            Failure failure = failures.pop();
            exchange.getResponseHeaders().add("Retry-After", failure.retryAfter());
            respond(exchange, failure.status(), new byte[0]);
        } else if (number.equals("version")) {
            String all = builds.keySet().stream().map(this::json).collect(Collectors.joining(",", "[", "]"));
            respond(exchange, 200, all.getBytes(UTF_8));
        } else {
            boolean known = builds.containsKey(number);
            respond(exchange, known ? 200 : 404, known ? json(number).getBytes(UTF_8) : new byte[0]);
        }
    }

    private void download(HttpExchange exchange) throws IOException {
        downloads++;
        String path = exchange.getRequestURI().getPath();
        byte[] jar = builds.get(path.substring(path.lastIndexOf('/') + 1));
        if (halfDownloads) {
            exchange.sendResponseHeaders(200, jar.length);
            exchange.getResponseBody().write(jar, 0, jar.length / 2);
            exchange.getResponseBody().flush();
            exchange.close();
        } else {
            respond(exchange, 200, jar);
        }
    }

    private String json(String number) {
        return """
                {"name": "%s (ac4def4)", "version_number": "%s", "version_type": "release", "game_versions": ["26.4"],
                 "loaders": ["paper"],
                 "files": [{"url": "/files/%s", "primary": true, "hashes": {"sha512": "%s"}}]}
                """.formatted(number, number, number, hash.isEmpty() ? sha512(builds.get(number)) : hash);
    }

    private static void respond(HttpExchange exchange, int status, byte[] body) throws IOException {
        exchange.sendResponseHeaders(status, body.length == 0 ? -1 : body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    static String sha512(byte[] jar) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(jar));
        } catch (NoSuchAlgorithmException impossible) {
            throw new AssertionError(impossible);
        }
    }
}
