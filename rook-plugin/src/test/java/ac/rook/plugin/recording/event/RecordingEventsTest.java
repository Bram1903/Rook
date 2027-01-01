/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.event;

import ac.rook.api.recording.RookRecordingSaveReason;
import ac.rook.api.recording.event.RookRecordingSaveEvent;
import ac.rook.plugin.api.ApiSession;
import ac.rook.plugin.api.TestPlugin;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;
import ac.rook.plugin.recording.storage.SavedListener;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RecordingEventsTest {

    @Test
    void aSavedRecordingIsHeardAfterItsPlayerLeft() {
        ApiSession session = new ApiSession();
        List<RookRecordingSaveEvent> heard = new ArrayList<>();
        RecordingEvents events = new RecordingEvents(session.events(), session.users());
        session.api().events().subscribe(new TestPlugin("Staff").plugin(), RookRecordingSaveEvent.class, heard::add);
        List<SavedListener> saved = new ArrayList<>();
        RecordingId id = new RecordingId(
                RecordingName.of("20261220-100000-Steve-punished").orElseThrow(),
                RecordingKind.AUTOMATIC,
                ApiSession.PLAYER);
        session.join();

        session.onConnection(user -> saved.add(events.saved(user)));
        session.quit();
        saved.getFirst().saved(new RecordingDetails(id, 9, new LinkedHashMap<>()), Path.of("steve.rook"));

        assertThat(heard).singleElement().satisfies(event -> {
            assertThat(event.user().uuid()).isEqualTo(ApiSession.PLAYER);
            assertThat(event.file()).isEqualTo(Path.of("steve.rook"));
            assertThat(event.recording().id()).isEqualTo("20261220-100000-Steve-punished");
            assertThat(event.reason()).isEqualTo(RookRecordingSaveReason.PUNISHED);
        });
    }
}
