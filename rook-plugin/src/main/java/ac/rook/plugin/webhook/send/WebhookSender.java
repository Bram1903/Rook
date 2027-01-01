/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.send;

import ac.rook.plugin.webhook.discord.DiscordPost;
import ac.rook.plugin.webhook.http.Invite;
import ac.rook.plugin.webhook.http.WebhookAddress;
import ac.rook.plugin.webhook.http.WebhookResponse;
import ac.rook.plugin.webhook.http.WebhookTransport;
import lombok.Getter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public final class WebhookSender {

    private static final int MAX_FAILURES = 3;
    private static final int MAX_SENDS = 10;
    private static final Duration RETRY = Duration.ofSeconds(2);

    private final String name;

    private final WebhookAddress address;

    private final UploadLimit uploadLimit;
    private final WebhookTransport transport;
    private final Sleeper sleeper;
    private final Consumer<String> log;
    private final WebhookQueue queue = new WebhookQueue();
    private final Thread thread;
    private boolean failing;

    @Getter
    private volatile boolean stopped;

    public WebhookSender(
            String name,
            WebhookAddress address,
            Optional<Invite> invite,
            WebhookTransport transport,
            Sleeper sleeper,
            Consumer<String> log) {
        this.name = name;
        this.address = address;
        this.uploadLimit = new UploadLimit(name, invite, log);
        this.transport = transport;
        this.sleeper = sleeper;
        this.log = log;
        this.thread = Thread.ofVirtual().name("Rook webhook " + name).unstarted(this::run);
    }

    public boolean sendsTo(WebhookAddress address, Optional<Invite> invite) {
        return this.address.equals(address) && uploadLimit.invite().equals(invite);
    }

    public void start() {
        thread.start();
    }

    public void add(DiscordPost post, Consumer<WebhookResult> onResult) {
        add(new QueuedPost(post, false, onResult));
    }

    // the first post a full queue leaves out
    public void addAlert(DiscordPost post) {
        add(new QueuedPost(post, true, _ -> {}));
    }

    private void add(QueuedPost queued) {
        if (!queue.add(queued)) {
            queued.complete(WebhookResult.failed("disabled until the next reload"));
        }
    }

    public void stop() {
        stopped = true;
        queue.close();
        thread.interrupt();
    }

    public void finish() {
        queue.close();
    }

    public void awaitFinish(Duration timeout) throws InterruptedException {
        if (!thread.join(timeout)) {
            stop();
        }
    }

    private void run() {
        try (transport) {
            for (Optional<QueuedPost> next = queue.next(); next.isPresent(); next = queue.next()) {
                sleeper.sleep(deliver(next.get()));
                int dropped = queue.droppedWhenEmpty();
                if (dropped > 0) {
                    log.accept("Dropped " + dropped + " messages to webhook " + name + ": too many messages");
                }
            }
        } catch (InterruptedException stopped) {
            List<QueuedPost> left = queue.clear();
            left.forEach(post -> post.complete(WebhookResult.failed("stopped")));
            if (!left.isEmpty()) {
                log.accept("Dropped " + left.size() + " messages to webhook " + name + ": stopped");
            }
        }
    }

    private Duration deliver(QueuedPost queued) throws InterruptedException {
        try {
            return attempt(queued);
        } catch (InterruptedException stopped) {
            queue.putBack(queued);
            throw stopped;
        }
    }

    private Duration attempt(QueuedPost queued) throws InterruptedException {
        DiscordPost post = queued.post();
        int failures = 0;
        for (int sends = 0; sends < MAX_SENDS; sends++) {
            if (post.file().isPresent()) {
                post = post.current(uploadLimit.bytes(transport));
            }
            WebhookResponse response = send(post);
            if (response.sent()) {
                failing = false;
                queued.complete(WebhookResult.sent(post.file().isPresent()));
                return response.delay();
            }
            if (response.gone()) {
                gone(queued, response.cause());
                return Duration.ZERO;
            }
            if (response.limited()) {
                sleeper.sleep(response.delay());
            } else if (response.tooLarge() && post.file().isPresent()) {
                post = post.withoutFile();
            } else if (response.retryable() && ++failures < MAX_FAILURES) {
                sleeper.sleep(RETRY.multipliedBy((long) failures * failures));
            } else {
                failed(queued, response.cause());
                return Duration.ZERO;
            }
        }
        failed(queued, "too many messages");
        return Duration.ZERO;
    }

    // without the text of the exception, which can have the address in it
    private WebhookResponse send(DiscordPost post) throws InterruptedException {
        try {
            return transport.send(address, post);
        } catch (IOException | RuntimeException _) {
            return WebhookResponse.NO_CONNECTION;
        }
    }

    private void gone(QueuedPost queued, String cause) {
        stopped = true;
        queue.close();
        log.accept("Disabled webhook " + name + " until the next reload: " + cause);
        WebhookResult result = WebhookResult.failed(cause);
        queued.complete(result);
        queue.clear().forEach(left -> left.complete(result));
    }

    private void failed(QueuedPost queued, String cause) {
        if (!failing) {
            log.accept("Failed to send to webhook " + name + ": " + cause);
        }
        failing = true;
        queued.complete(WebhookResult.failed(cause));
    }
}
