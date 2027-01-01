/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.event;

import ac.rook.api.recording.event.RookRecordingStorageEvent;
import ac.rook.api.recording.event.RookRecordingStoredEvent;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.storage.failure.StorageFailure;
import ac.rook.plugin.storage.upload.UploadListener;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

class StorageEventsTest {

    private final ApiSession session = new ApiSession();
    private final List<String> heard = new CopyOnWriteArrayList<>();
    private final StorageEvents events = new StorageEvents(session.events(), new UploadListener() {

        @Override
        public void failing(StorageFailure failure, String cause) {
            heard.add("alert " + failure);
        }

        @Override
        public void working() {
            heard.add("alert working");
        }
    });

    @BeforeEach
    void subscribe() {
        Plugin plugin = new TestPlugin("Network").plugin();
        session.api()
                .events()
                .subscribe(
                        plugin,
                        RookRecordingStoredEvent.class,
                        event -> heard.add(event.recording().id()));
        session.api()
                .events()
                .subscribe(plugin, RookRecordingStorageEvent.class, event -> heard.add("event " + event.status()));
    }

    @Test
    void waitForThePluginsAndComeInTheirOrder() throws InterruptedException {
        assertThat(events.stored(recording())).isTrue();
        events.failing(StorageFailure.FULL, "no room");
        events.working();
        Thread.sleep(50);
        assertThat(heard).isEmpty();

        events.start();
        for (int waited = 0; heard.size() < 5 && waited < 500; waited++) {
            Thread.sleep(10);
        }

        assertThat(heard)
                .containsExactly(
                        "20261219-100000-Steve-punished", "alert FULL", "event FULL", "alert working", "event WORKING");
    }

    @Test
    void afterTheStopNobodyHearsOfOne() {
        events.start();
        events.stop();

        assertThat(events.stored(recording())).isFalse();
    }

    private static RecordingDetails recording() {
        RecordingName name = RecordingName.of("20261219-100000-Steve-punished").orElseThrow();
        return new RecordingDetails(
                new RecordingId(name, RecordingKind.AUTOMATIC, new UUID(1, 1)), 1, new LinkedHashMap<>());
    }
}
