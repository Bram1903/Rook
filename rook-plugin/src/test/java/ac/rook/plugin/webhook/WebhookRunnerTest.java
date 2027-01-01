/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.webhook;

import ac.rook.api.alert.event.RookAlertEvent;
import ac.rook.core.config.RookConfig;
import ac.rook.core.config.message.command.WebhookText;
import ac.rook.core.config.section.MemorySection;
import ac.rook.core.recording.session.summary.SessionSummary;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.recording.event.PaperRecordingSaveEvent;
import ac.rook.plugin.api.recording.store.PaperStoredRecording;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.webhook.config.WebhookConfig;
import ac.rook.plugin.webhook.http.WebhookResponse;
import ac.rook.plugin.webhook.send.WebhookResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;

import static org.assertj.core.api.Assertions.assertThat;

class WebhookRunnerTest {

    private final ApiSession session = new ApiSession();
    private final List<FakeTransport> transports = new ArrayList<>();
    private final WebhookRunner webhooks = new WebhookRunner(
            session.rook().plugin(), session.api().events(), session.serverName(), session.serverPlaceholders(), () -> {
                transports.add(new FakeTransport());
                return transports.getLast();
            });

    @AfterEach
    void stop() {
        webhooks.stop();
    }

    @Test
    void postsNothingWhileNoPostNamesAWebhook() {
        reload(Map.of());
        session.join();

        session.tickEnd();
        webhooks.stop();

        assertThat(transports)
                .singleElement()
                .satisfies(transport -> assertThat(transport.posts()).isEmpty());
    }

    @Test
    void anAlertIsPostedWithItsPlayerAndChecks() {
        reload(Map.of("flags.webhook", "staff"));
        session.join();

        session.tickEnd();
        webhooks.stop();

        assertThat(transports.getFirst().texts()).singleElement().satisfies(text -> {
            assertThat(text).startsWith("### Rook Alert\n");
            assertThat(text).contains("**Player** Steve", "**Cheat** VL[1] ×1", "Fast\\: tick");
        });
    }

    @Test
    void theTextsOfAPostMayUsePlaceholdersOfOtherPlugins() {
        session.serverPlaceholders()
                .source((player, placeholder) -> placeholder.equals("%player_world%")
                        ? player.orElseThrow().equals(ApiSession.PLAYER) ? "§aworld_nether" : ""
                        : placeholder);
        reload(Map.of("flags.webhook", "staff", "flags.title", "%player_world% %none%"));
        session.join();

        session.tickEnd();
        webhooks.stop();

        assertThat(transports.getFirst().texts())
                .singleElement()
                .satisfies(text -> assertThat(text).startsWith("### world\\_nether %none%\n"));
    }

    @Test
    void onlyChecksOfTheLevelAndWithAPunishmentArePostedWhereConfigured() {
        reload(Map.of("flags.webhook", "staff", "flags.from-level", "5"));
        session.join();
        session.tickEnd();
        reload(Map.of("flags.webhook", "staff", "flags.only-punishable", "true"));
        session.tickEnd();
        session.config().swap(RookConfig.defaults(ApiSession.REGISTRY));
        session.tickEnd();
        webhooks.stop();

        assertThat(transports.getFirst().texts())
                .singleElement()
                .satisfies(text -> assertThat(text).contains("VL[2]"));
    }

    @Test
    void aPunishmentIsPostedWithItsCommand() throws Exception {
        reload(Map.of("punishments.webhook", "staff"));
        session.join();

        session.tickEnd();
        session.tickEnd();
        FakeTransport transport = transports.getFirst();
        for (int waited = 0; transport.posts().isEmpty() && waited < 500; waited++) {
            Thread.sleep(10);
        }

        assertThat(transport.texts()).singleElement().satisfies(text -> {
            assertThat(text).startsWith("### Rook Punishment\n");
            assertThat(text).contains("**Check** Cheat VL[2]", "**Command** kick Steve Cheat");
        });
    }

    @Test
    void alertsDoNotPushAPunishmentOutOfAFullQueue() throws Exception {
        CountDownLatch slow = new CountDownLatch(1);
        reload(Map.of("flags.webhook", "staff", "flags.combine-seconds", "0", "punishments.webhook", "staff"));
        transports.getFirst().respond(_ -> {
            slow.await();
            return new WebhookResponse(200, Duration.ZERO);
        });
        session.join();

        for (int tick = 0; tick < 150; tick++) {
            session.tickEnd();
        }
        slow.countDown();
        webhooks.stop();

        assertThat(transports.getFirst().texts()).anyMatch(text -> text.startsWith("### Rook Punishment\n"));
    }

    @Test
    void aCancelledAlertIsNotPosted() {
        reload(Map.of("flags.webhook", "staff"));
        session.api()
                .events()
                .subscribe(new TestPlugin("Staff").plugin(), RookAlertEvent.class, event -> event.cancelled(true));
        session.join();

        session.tickEnd();
        webhooks.stop();

        assertThat(transports.getFirst().posts()).isEmpty();
    }

    @Test
    void whatALimitTookIsPostedAsItsOwnPost() {
        reload(Map.of("connection.webhook", "staff"));
        session.join();

        session.limitAHit();
        webhooks.stop();

        assertThat(transports.getFirst().texts()).singleElement().satisfies(text -> {
            assertThat(text).startsWith("### Rook Connection\n");
            assertThat(text).contains("**Lag Spike** Hit cancelled ×1");
        });
    }

    @Test
    void aSavedRecordingIsPostedWithItsFile(@TempDir Path folder) throws Exception {
        Path file = Files.writeString(folder.resolve("steve-punished.rook"), "recording");
        EventListeners<PaperRecordingSaveEvent> saves = session.events().listeners(PaperRecordingSaveEvent.class);
        reload(Map.of("recordings.webhook", "staff"));
        session.join();

        saves.call(new PaperRecordingSaveEvent(session.user(), file, punished()));
        webhooks.stop();

        assertThat(transports.getFirst().posts())
                .singleElement()
                .satisfies(post -> assertThat(post.file()).isEqualTo(Optional.of(file)));
        assertThat(transports.getFirst().texts().getFirst())
                .contains(
                        "**Saved** punished",
                        "**Length** 1m30s from <t:1797760800:f>",
                        "**Flags** Reach ×3, Timer ×1",
                        "**Punishments** 1",
                        "**File** steve-punished.rook, 0.0 MiB");
    }

    private static PaperStoredRecording punished() {
        RecordingId id = new RecordingId(
                RecordingName.of("20261220-100000-Steve-punished").orElseThrow(),
                RecordingKind.AUTOMATIC,
                ApiSession.PLAYER);
        SequencedMap<String, String> entries = new SessionSummary(Map.of("Timer", 1, "Reach", 3), 0, 1).entries();
        entries.put("length.nanos", Long.toString(Duration.ofSeconds(90).toNanos()));
        return new PaperStoredRecording(new RecordingDetails(id, 9, entries));
    }

    @Test
    void aRecordingLeavesTheDiskOnlyOnceDiscordHasIt(@TempDir Path folder) throws Exception {
        List<Path> deleted = new CopyOnWriteArrayList<>();
        EventListeners<PaperRecordingSaveEvent> saves = session.events().listeners(PaperRecordingSaveEvent.class);
        webhooks.deleteRecordings(deleted::add);
        reload(Map.of("recordings.webhook", "staff"));
        session.join();
        transports.getFirst().respond(200).respond(413).respond(200).respond(400);

        for (String name : List.of("sent.rook", "large.rook", "failed.rook")) {
            Path file = Files.writeString(folder.resolve(name), "recording");
            saves.call(new PaperRecordingSaveEvent(session.user(), file, punished()));
        }
        webhooks.stop();

        assertThat(deleted).containsExactly(folder.resolve("sent.rook"));
        assertThat(transports.getFirst().texts().get(2)).contains("too large for Discord", "large.rook");
    }

    @Test
    void aReloadStartsOnlyWebhooksWhoseUrlChanged() {
        reload(Map.of());
        reload(Map.of("flags.webhook", "staff"));
        assertThat(transports).hasSize(1);

        reload(Map.of("webhooks.staff.url", FakeTransport.URL + "-2"));

        assertThat(transports).hasSize(2);
    }

    @Test
    void aTestPostReportsWhetherItWasSent() {
        List<WebhookResult> results = new ArrayList<>();
        reload(Map.of("webhooks.other.url", ""));

        webhooks.test("staff", WebhookText.DEFAULT.test(), results::add);
        webhooks.test("other", WebhookText.DEFAULT.test(), results::add);
        webhooks.stop();

        assertThat(webhooks.names()).containsExactlyInAnyOrder("staff", "other");
        assertThat(results).hasSize(2).filteredOn(WebhookResult::sent).hasSize(1);
    }

    private void reload(Map<String, String> settings) {
        Map<String, String> file = new HashMap<>(Map.of("webhooks.staff.url", FakeTransport.URL));
        file.putAll(settings);
        webhooks.reload(WebhookConfig.read(new MemorySection(file)));
    }
}
