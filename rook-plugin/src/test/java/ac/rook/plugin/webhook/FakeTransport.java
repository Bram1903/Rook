/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook;

import ac.rook.plugin.webhook.discord.DiscordPost;
import ac.rook.plugin.webhook.http.Invite;
import ac.rook.plugin.webhook.http.WebhookAddress;
import ac.rook.plugin.webhook.http.WebhookResponse;
import ac.rook.plugin.webhook.http.WebhookTransport;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.List;
import java.util.OptionalInt;
import java.util.Queue;
import java.util.concurrent.CopyOnWriteArrayList;

public final class FakeTransport implements WebhookTransport {

    // no webhook of Discord's
    public static final String URL = "https://discord.com/api/webhooks/1234/made-up-token";

    private final Queue<Response> responses = new ArrayDeque<>();
    private final List<DiscordPost> posts = new CopyOnWriteArrayList<>();
    private volatile boolean closed;
    private volatile OptionalInt boostLevel = OptionalInt.empty();

    public FakeTransport respond(int status) {
        return respond(status, Duration.ZERO);
    }

    public FakeTransport respond(int status, Duration delay) {
        return respond(_ -> new WebhookResponse(status, delay));
    }

    public FakeTransport respond(Response response) {
        responses.add(response);
        return this;
    }

    @Override
    public WebhookResponse send(WebhookAddress address, DiscordPost post) throws IOException, InterruptedException {
        posts.add(post);
        Response response = responses.poll();
        return response == null ? new WebhookResponse(200, Duration.ZERO) : response.to(post);
    }

    @Override
    public void close() {
        closed = true;
    }

    public boolean closed() {
        return closed;
    }

    public List<DiscordPost> posts() {
        return posts;
    }

    // the texts of each post as Discord shows them, below one another
    public List<String> texts() {
        return posts.stream()
                .map(post -> text(JsonParser.parseString(post.json())))
                .toList();
    }

    public FakeTransport boostLevel(int level) {
        boostLevel = OptionalInt.of(level);
        return this;
    }

    @Override
    public OptionalInt boostLevel(Invite invite) {
        return boostLevel;
    }

    private static String text(JsonElement element) {
        if (element.isJsonArray()) {
            StringBuilder texts = new StringBuilder();
            element.getAsJsonArray().forEach(part -> texts.append(text(part)));
            return texts.toString();
        }
        if (!element.isJsonObject()) {
            return "";
        }
        JsonObject component = element.getAsJsonObject();
        String own = component.has("content") ? component.get("content").getAsString() + "\n" : "";
        return own + (component.has("components") ? text(component.get("components")) : "");
    }

    @FunctionalInterface
    public interface Response {

        WebhookResponse to(DiscordPost post) throws IOException, InterruptedException;
    }
}
