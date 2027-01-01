/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook;

import ac.rook.api.RookRegistration;
import ac.rook.api.event.RookEvents;
import ac.rook.core.RookLogger;
import ac.rook.core.config.message.Message;
import ac.rook.plugin.staff.alert.combine.AsyncDelay;
import ac.rook.plugin.text.Palette;
import ac.rook.plugin.text.server.ServerName;
import ac.rook.plugin.text.server.ServerPlaceholders;
import ac.rook.plugin.webhook.config.PostConfig;
import ac.rook.plugin.webhook.config.WebhookConfig;
import ac.rook.plugin.webhook.config.WebhookTarget;
import ac.rook.plugin.webhook.discord.DiscordMessage;
import ac.rook.plugin.webhook.discord.DiscordPost;
import ac.rook.plugin.webhook.discord.DiscordText;
import ac.rook.plugin.webhook.http.HttpTransport;
import ac.rook.plugin.webhook.http.WebhookTransport;
import ac.rook.plugin.webhook.post.PostSender;
import ac.rook.plugin.webhook.post.WebhookPost;
import ac.rook.plugin.webhook.post.WebhookPosts;
import ac.rook.plugin.webhook.send.WebhookResult;
import ac.rook.plugin.webhook.send.WebhookSender;
import org.bukkit.plugin.Plugin;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class WebhookRunner {

    private static final Duration STOP_TIMEOUT = Duration.ofSeconds(3);

    private final Plugin plugin;
    private final RookEvents events;
    private final ServerName server;
    private final ServerPlaceholders placeholders;
    private final Supplier<WebhookTransport> transports;
    private final Map<String, WebhookSender> senders = new HashMap<>();
    private List<WebhookPost<?>> posts = List.of();
    private List<RookRegistration> registrations = List.of();
    private volatile WebhookConfig webhooks = WebhookConfig.NONE;
    private volatile Consumer<Path> deleteRecording = _ -> {};

    public WebhookRunner(
            Plugin plugin,
            RookEvents events,
            ServerName server,
            ServerPlaceholders placeholders,
            Supplier<WebhookTransport> transports) {
        this.plugin = plugin;
        this.events = events;
        this.server = server;
        this.placeholders = placeholders;
        this.transports = transports;
    }

    public static WebhookRunner toDiscord(
            Plugin plugin, RookEvents events, ServerName server, ServerPlaceholders placeholders) {
        return new WebhookRunner(plugin, events, server, placeholders, HttpTransport::new);
    }

    public synchronized void reload(WebhookConfig reloaded) {
        stopPosts();
        webhooks = reloaded;
        senders.entrySet().removeIf(sender -> stopChanged(sender.getKey(), sender.getValue()));
        reloaded.webhooks().values().forEach(this::startSender);
        posts = WebhookPosts.of(reloaded, this::sender, new AsyncDelay(plugin), file -> deleteRecording.accept(file));
        registrations = posts.stream().map(post -> post.listen(events, plugin)).toList();
    }

    // set later, since the recordings start after the webhooks and stop before them
    public void deleteRecordings(Consumer<Path> delete) {
        this.deleteRecording = delete;
    }

    public List<String> names() {
        return List.copyOf(webhooks.webhooks().keySet());
    }

    public synchronized void test(String name, Message text, Consumer<WebhookResult> onResult) {
        WebhookSender sender = senders.get(name);
        if (sender == null) {
            onResult.accept(WebhookResult.failed("no url"));
            return;
        }
        sender.add(testPost(webhooks.webhooks().get(name), text), onResult);
    }

    public synchronized void stop() {
        stopPosts();
        senders.values().forEach(WebhookSender::finish);
        Instant end = Instant.now().plus(STOP_TIMEOUT);
        try {
            for (WebhookSender sender : senders.values()) {
                sender.awaitFinish(Duration.between(Instant.now(), end));
            }
        } catch (InterruptedException interrupted) {
            senders.values().forEach(WebhookSender::stop);
            Thread.currentThread().interrupt();
        }
        senders.clear();
    }

    private void stopPosts() {
        registrations.forEach(RookRegistration::close);
        posts.forEach(WebhookPost::flush);
        registrations = List.of();
        posts = List.of();
    }

    private boolean stopChanged(String name, WebhookSender sender) {
        WebhookTarget target = webhooks.webhooks().get(name);
        boolean same = target != null
                && target.address()
                        .filter(address -> sender.sendsTo(address, target.invite()))
                        .isPresent();
        if (same && !sender.stopped()) {
            return false;
        }
        sender.stop();
        return true;
    }

    private void startSender(WebhookTarget target) {
        target.address()
                .ifPresent(address -> senders.computeIfAbsent(target.name(), name -> {
                    WebhookSender sender = new WebhookSender(
                            name, address, target.invite(), transports.get(), Thread::sleep, RookLogger.LOG::warn);
                    sender.start();
                    return sender;
                }));
    }

    private Optional<PostSender> sender(PostConfig post) {
        WebhookSender sender = senders.get(post.webhook());
        if (sender == null) {
            return Optional.empty();
        }
        WebhookTarget target = webhooks.webhooks().get(post.webhook());
        return Optional.of(new PostSender(post, target, sender, server, placeholders));
    }

    private DiscordPost testPost(WebhookTarget target, Message text) {
        DiscordText written = new DiscordText(placeholder -> placeholders.value(Optional.empty(), placeholder));
        return DiscordMessage.titled("Rook Test")
                .sender(target.username(), target.avatar())
                .colour(Palette.MARK.colour().value())
                .lines(List.of(written.markdown(text)))
                .footer(server.get())
                .post();
    }
}
