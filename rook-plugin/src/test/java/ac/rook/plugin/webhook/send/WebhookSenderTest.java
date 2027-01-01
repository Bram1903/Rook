/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook.send;

import ac.rook.plugin.webhook.FakeTransport;
import ac.rook.plugin.webhook.discord.DiscordPost;
import ac.rook.plugin.webhook.http.Invite;
import ac.rook.plugin.webhook.http.WebhookAddress;
import ac.rook.plugin.webhook.http.WebhookResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;

import static org.assertj.core.api.Assertions.assertThat;

class WebhookSenderTest {

    private static final Duration FINISH = Duration.ofSeconds(5);

    private final FakeTransport transport = new FakeTransport();
    private final List<Duration> pauses = new CopyOnWriteArrayList<>();
    private final List<String> log = new CopyOnWriteArrayList<>();
    private final List<WebhookResult> results = new CopyOnWriteArrayList<>();
    private final WebhookSender sender = new WebhookSender(
            "staff",
            WebhookAddress.of(FakeTransport.URL).orElseThrow(),
            Invite.of("https://discord.gg/abc"),
            transport,
            pauses::add,
            log::add);

    @AfterEach
    void showsNoAddress() {
        sender.stop();
        assertThat(log).allSatisfy(line -> assertThat(line).doesNotContain("1234", "made-up-token", "discord.com"));
    }

    @Test
    void aRateLimitWaitsAndSendsThePostOnce() throws Exception {
        transport.respond(429, Duration.ofSeconds(7));

        post("a");
        finish();

        assertThat(transport.posts()).extracting(DiscordPost::json).containsExactly("a", "a");
        assertThat(pauses).startsWith(Duration.ofSeconds(7));
        assertThat(results).containsExactly(WebhookResult.sent(false));
        assertThat(log).isEmpty();
    }

    @Test
    void noConnectionIsTriedThreeTimesWithAGrowingWaitAndLoggedOnce() throws Exception {
        for (int failure = 0; failure < 6; failure++) {
            transport.respond(_ -> {
                throw new IOException("connect to " + FakeTransport.URL);
            });
        }

        post("a");
        post("b");
        post("c");
        finish();

        assertThat(transport.posts()).extracting(DiscordPost::json).containsExactly("a", "a", "a", "b", "b", "b", "c");
        assertThat(pauses.subList(0, 2)).isSorted().doesNotHaveDuplicates();
        assertThat(log).containsExactly("Failed to send to webhook staff: no connection");
        assertThat(results)
                .containsExactly(
                        WebhookResult.failed("no connection"),
                        WebhookResult.failed("no connection"),
                        WebhookResult.sent(false));
    }

    @Test
    void aDeletedWebhookStopsUntilTheReload() throws Exception {
        transport.respond(404);

        post("a");
        post("b");
        finish();
        post("c");

        assertThat(transport.posts()).extracting(DiscordPost::json).containsExactly("a");
        assertThat(sender.stopped()).isTrue();
        assertThat(transport.closed()).isTrue();
        assertThat(log).containsExactly("Disabled webhook staff until the next reload: Discord responded with 404");
        assertThat(results).hasSize(3).noneMatch(WebhookResult::sent);
    }

    @Test
    void aFullQueueDropsItsOldestAndLogsHowMany() throws Exception {
        for (int post = 0; post < WebhookQueue.SIZE + 5; post++) {
            post(Integer.toString(post));
        }
        finish();

        assertThat(transport.posts()).hasSize(WebhookQueue.SIZE);
        assertThat(transport.posts().getFirst().json()).isEqualTo("5");
        assertThat(log).containsExactly("Dropped 5 messages to webhook staff: too many messages");
    }

    @Test
    void aFullQueueDropsAnAlertBeforeAnotherPost() throws Exception {
        post("punishment");
        for (int post = 0; post < WebhookQueue.SIZE; post++) {
            sender.addAlert(new DiscordPost("alert " + post, Optional.empty(), ""));
        }
        post("recording");
        finish();

        assertThat(transport.posts()).hasSize(WebhookQueue.SIZE);
        assertThat(transport.posts()).extracting(DiscordPost::json).contains("punishment", "recording", "alert 2");
        assertThat(transport.posts()).extracting(DiscordPost::json).doesNotContain("alert 0", "alert 1");
    }

    @Test
    void aFileTooLargeForDiscordIsLeftOut(@TempDir Path folder) throws Exception {
        Path file = Files.writeString(folder.resolve("session.rook"), "recording");
        transport.boostLevel(0).respond(413);

        sender.add(new DiscordPost("a", Optional.of(file), "b"), results::add);
        finish();

        assertThat(transport.posts())
                .extracting(DiscordPost::file)
                .containsExactly(Optional.of(file), Optional.empty());
        assertThat(results).containsExactly(WebhookResult.sent(false));
    }

    @Test
    void theBoostLevelOfTheServerSetsHowLargeAFileMayBe(@TempDir Path folder) throws Exception {
        Path file = folder.resolve("session.rook");
        try (RandomAccessFile sparse = new RandomAccessFile(file.toFile(), "rw")) {
            sparse.setLength(30L << 20);
        }
        DiscordPost post = new DiscordPost("with", Optional.of(file), "without");

        assertThat(post.current(new UploadLimit("staff", Invite.of("abc"), log::add).bytes(transport.boostLevel(2))))
                .isEqualTo(post);
        assertThat(post.current(new UploadLimit("staff", Invite.of("abc"), log::add).bytes(transport.boostLevel(1)))
                        .json())
                .isEqualTo("without");
    }

    @Test
    void aStopDoesNotWaitForDiscordLongerThanGiven() throws Exception {
        CountDownLatch sending = new CountDownLatch(1);
        transport.respond(_ -> {
            sending.countDown();
            Thread.sleep(Duration.ofMinutes(1));
            return new WebhookResponse(200, Duration.ZERO);
        });
        post("a");
        post("b");
        sender.start();
        sending.await();

        sender.finish();
        sender.awaitFinish(Duration.ofMillis(20));
        sender.awaitFinish(FINISH);

        assertThat(transport.closed()).isTrue();
        assertThat(log).containsExactly("Dropped 2 messages to webhook staff: stopped");
        assertThat(results).hasSize(2).noneMatch(WebhookResult::sent);
    }

    private void post(String json) {
        sender.add(new DiscordPost(json, Optional.empty(), json), results::add);
    }

    private void finish() throws InterruptedException {
        sender.start();
        sender.finish();
        sender.awaitFinish(FINISH);
    }
}
