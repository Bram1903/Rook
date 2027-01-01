/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.http;

import ac.rook.core.BuildInfo;
import ac.rook.plugin.webhook.discord.DiscordPost;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Path;
import java.time.Duration;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.Executors;

public final class HttpTransport implements WebhookTransport {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration RESPONSE_TIMEOUT = Duration.ofSeconds(20);
    private static final Duration UPLOAD_TIMEOUT = Duration.ofMinutes(2);
    private static final int OK = 200;
    // https://docs.discord.com/developers/reference#user-agent
    private static final String USER_AGENT = "DiscordBot (https://rook.ac, " + BuildInfo.VERSION + ")";

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .executor(Executors.newVirtualThreadPerTaskExecutor())
            .build();

    @Override
    public WebhookResponse send(WebhookAddress address, DiscordPost post) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(address.uri()).header("User-Agent", USER_AGENT);
        if (post.file().isPresent()) {
            upload(request, post.json(), post.file().get());
        } else {
            request.timeout(RESPONSE_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .POST(BodyPublishers.ofString(post.json()));
        }
        HttpResponse<Void> response = client.send(request.build(), BodyHandlers.discarding());
        return WebhookResponse.of(response.statusCode(), response.headers()::firstValue);
    }

    @Override
    public OptionalInt boostLevel(Invite invite) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(invite.uri())
                .header("User-Agent", USER_AGENT)
                .timeout(RESPONSE_TIMEOUT)
                .build();
        HttpResponse<String> response = client.send(request, BodyHandlers.ofString());
        return response.statusCode() == OK ? boostLevel(response.body()) : OptionalInt.empty();
    }

    @Override
    public void close() {
        client.shutdownNow();
    }

    static OptionalInt boostLevel(String invite) {
        try {
            JsonObject guild = JsonParser.parseString(invite).getAsJsonObject().getAsJsonObject("guild");
            return OptionalInt.of(guild.get("premium_tier").getAsInt());
        } catch (JsonParseException | IllegalStateException | NullPointerException _) {
            return OptionalInt.empty();
        }
    }

    // https://docs.discord.com/developers/reference#uploading-files
    private static void upload(HttpRequest.Builder request, String json, Path file) throws IOException {
        String boundary = UUID.randomUUID().toString();
        String head = """
                --%s
                Content-Disposition: form-data; name="payload_json"
                Content-Type: application/json

                %s
                --%s
                Content-Disposition: form-data; name="files[0]"; filename="%s"
                Content-Type: application/octet-stream

                """.replace("\n", "\r\n").formatted(boundary, json, boundary, file.getFileName());
        request.timeout(UPLOAD_TIMEOUT)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(BodyPublishers.concat(
                        BodyPublishers.ofString(head),
                        BodyPublishers.ofFile(file),
                        BodyPublishers.ofString("\r\n--" + boundary + "--\r\n")));
    }
}
