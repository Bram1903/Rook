/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session;

import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;
import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.codec.Codecs;
import ac.rook.core.recording.file.read.RecordingEnds;
import ac.rook.core.recording.file.read.RecordingReader;
import ac.rook.core.recording.request.RecordingLabel;
import ac.rook.core.recording.request.RecordingRequest;
import ac.rook.core.recording.request.WaitingRecordings;
import ac.rook.core.recording.save.ClosedRecording;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.save.SaveReason;
import ac.rook.core.recording.session.summary.SessionSummary;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

class RecordingSaveTest {

    private static final RecordingRequest STAFF = new RecordingRequest(RecordingLabel.UNKNOWN, "Staff");

    @TempDir
    Path folder;

    private int connections;

    @Test
    void aStoppedRecordingShieldsThePlayerNoLonger() throws Exception {
        RecordedConnection connection = new RecordedConnection(folder, Release.V26_4);
        RecordingRequest cheating = new RecordingRequest(RecordingLabel.CHEATING, "Staff", false);
        connection.recordings().waiting().start("Player", cheating, RecordedConnection.OPENED);
        connection.loginIntoPlay(Release.V26_4);
        List<Boolean> mitigatesAndPunishes = new ArrayList<>();
        connection.onSession(session -> {
            mitigatesAndPunishes.add(session.mitigates());
            mitigatesAndPunishes.add(session.punishes());
            connection.recordings().stop(session, STAFF, 9_000);
            mitigatesAndPunishes.add(session.mitigates());
            mitigatesAndPunishes.add(session.punishes());
        });

        connection.close();
        assertThat(mitigatesAndPunishes).containsExactly(false, false, true, true);
    }

    @Test
    void aSessionWithNoReasonIsDeletedAndOneWithEachReasonIsSavedForIt() throws Exception {
        assertThat(closed(Map.of(), _ -> {}).saved()).isFalse();

        assertThat(saved(SaveReason.FLAGGED, decision("flag"))).isEqualTo(SaveReason.FLAGGED);
        assertThat(saved(SaveReason.MITIGATED, decision("mitigate"))).isEqualTo(SaveReason.MITIGATED);
        assertThat(saved(SaveReason.MITIGATED, decision("drop"))).isEqualTo(SaveReason.MITIGATED);
        assertThat(saved(SaveReason.PUNISHED, decision("punish"))).isEqualTo(SaveReason.PUNISHED);
        assertThat(saved(SaveReason.PUNISHED, decision("external-punishment"))).isEqualTo(SaveReason.PUNISHED);
        assertThat(saved(SaveReason.DISCONNECTED, decision("disconnect"))).isEqualTo(SaveReason.DISCONNECTED);
        assertThat(closed(Map.of(), decision("disconnect")).saved()).isFalse();
        assertThat(closed(Map.of(), decision("punish")).saved()).isTrue();
        assertThat(saved(
                        SaveReason.NOTED,
                        connection -> connection.onSession(
                                session -> connection.recordings().note(session, "Staff", "watch the jump", 10))))
                .isEqualTo(SaveReason.NOTED);
        assertThat(saved(SaveReason.ALWAYS, _ -> {})).isEqualTo(SaveReason.ALWAYS);
        assertThat(saved(SaveReason.FLAGGED, decision("alert"))).isNull();
    }

    @Test
    void theFirstSaveReasonTheSessionHasNamesIt() throws Exception {
        Map<String, String> both = Map.of("recordings.save", "punished, flagged");

        assertThat(closed(both, decision("flag")).reason()).isEqualTo(SaveReason.FLAGGED);
        assertThat(closed(both, decision("flag").andThen(decision("punish"))).reason())
                .isEqualTo(SaveReason.PUNISHED);
    }

    @Test
    void withEveryoneOffASessionNothingWaitsForLeavesNoFile() throws Exception {
        RecordedConnection connection = connection(Map.of("recordings.everyone", "false", "recordings.save", "always"));
        connection.loginIntoPlay(Release.V26_4);
        connection.flag(10);

        assertThat(connection.close()).isEmpty();
        assertThat(Files.exists(connection.file())).isFalse();
        assertThat(connection.closed()).isEmpty();
    }

    @Test
    void aStartWaitingForThePlayerRecordsItsNextSessionAsManualUnderItsLabel() throws Exception {
        RecordedConnection connection = connection(Map.of("recordings.everyone", "false", "recordings.save", ""));
        connection.recordings().waiting().start("player", new RecordingRequest(RecordingLabel.LEGIT, "Staff"), 0);
        connection.loginIntoPlay(Release.V26_4);
        List<FileRecord> records = connection.close();

        assertThat(((FileRecord.Header) records.getFirst()).entries())
                .containsEntry("recording", "manual")
                .containsEntry("recording.label", "legit")
                .containsEntry("recording.started-by", "Staff")
                .containsEntry("checks.keep-alive.enabled", "true")
                .containsEntry("recordings.everyone", "false");
        ClosedRecording closed = connection.closed().getFirst();
        assertThat(closed.saved()).isTrue();
        assertThat(closed.request()).isEqualTo(new RecordingRequest(RecordingLabel.LEGIT, "Staff"));
        assertThat(closed.reason()).isNull();
        assertThat(connection.recordings().waiting().waiting(0)).isEmpty();
    }

    @Test
    void aSessionWithALabelIsSavedAsLabelled() throws Exception {
        RecordedConnection connection = connection(savedFor(SaveReason.LABELLED));
        connection.recordings().waiting().start("Player", new RecordingRequest(RecordingLabel.CHEATING, "Staff"), 0);
        connection.loginIntoPlay(Release.V26_4);
        connection.close();

        assertThat(connection.closed().getFirst().reason()).isEqualTo(SaveReason.LABELLED);
    }

    @Test
    void aStartWaitsTwoMinutesAndNoLonger() throws Exception {
        RecordedConnection connection = connection(Map.of("recordings.everyone", "false", "recordings.save", ""));
        connection.recordings().waiting().start("Player", STAFF, 0);
        connection.advanceTo(WaitingRecordings.START_NANOS);
        connection.loginIntoPlay(Release.V26_4);

        assertThat(connection.close()).isEmpty();
    }

    @Test
    void aPromotedSessionOfEveryPlayerIsSavedAsManualAndStopSavesIt() throws Exception {
        RecordedConnection connection = connection(Map.of());
        connection.loginIntoPlay(Release.V26_4);
        boolean[] promoted = new boolean[2];
        connection.onSession(session -> {
            promoted[0] = connection.recordings().promote(session, STAFF, 10);
            promoted[1] = connection.recordings().promote(session, STAFF, 11);
        });
        connection.onSession(session -> connection.recordings().stop(session, STAFF, 12));
        List<FileRecord> records = connection.close();

        assertThat(promoted).containsExactly(true, false);
        assertThat(((FileRecord.End) records.getLast()).reason()).isEqualTo("stopped by Staff");
        assertThat(records)
                .filteredOn(record -> record instanceof FileRecord.Note note
                        && "Staff".equals(note.entries().get("promoted")))
                .hasSize(1);
        assertThat(connection.closed())
                .singleElement()
                .satisfies(closed -> assertThat(closed.request()).isEqualTo(STAFF));
    }

    @Test
    void theLastBlockHoldsHowMuchTheSessionFlaggedAndWasPunished() throws Exception {
        RecordedConnection connection = connection(Map.of());
        connection.loginIntoPlay(Release.V26_4);
        for (String kind : List.of("flag", "alert", "flag", "mitigate", "punish", "punished")) {
            decision(kind).accept(connection);
        }
        connection.close();

        RecordingEnds ends = new RecordingReader(new Codecs(Optional.empty())).ends(connection.file());
        assertThat(ends.end().flatMap(SessionSummary::of)).hasValueSatisfying(summary -> {
            assertThat(summary.totalFlags()).isEqualTo(2);
            assertThat(summary.mitigations()).isEqualTo(1);
            assertThat(summary.punishments()).isEqualTo(1);
        });
    }

    @Test
    void theEndSaysWhoRequestedARecordingThatRanAlready() throws Exception {
        RecordedConnection connection = connection(Map.of());
        connection.loginIntoPlay(Release.V26_4);
        connection.onSession(session -> connection.recordings().stop(session, STAFF, 12));

        assertThat(end(connection).summary()).containsEntry("recording.started-by", "Staff");
    }

    // it waits for the rest of its connection, which may still give a reason to save it
    @Test
    void theEndOfOneThatEndedEarlySaysWhoSavedItLater() throws Exception {
        RecordedConnection connection = connection(savedFor(SaveReason.PUNISHED));
        connection.pluginSaves(new PluginSave("Network", "Banned by the network"));
        connection.loginIntoPlay(Release.V26_4);
        decision("mitigate").accept(connection);
        connection.onSession(session -> session.stopEarly("full", 20));
        assertThat(connection.closed()).isEmpty();

        FileRecord.End end = end(connection);

        assertThat(end.reason()).isEqualTo("full");
        assertThat(end.nanos()).isEqualTo(20);
        assertThat(end.summary())
                .containsEntry("saved.by", "Network")
                .containsEntry("saved.for", "Banned by the network");
        assertThat(connection.closed()).extracting(ClosedRecording::reason).containsExactly(SaveReason.PLUGIN);
    }

    @Test
    void aRequestForOneThatEndedEarlyIsInItsEnd() throws Exception {
        RecordedConnection connection = connection(savedFor(SaveReason.PUNISHED));
        connection.loginIntoPlay(Release.V26_4);
        decision("mitigate").accept(connection);
        connection.onSession(session -> session.stopEarly("full", 20));
        connection.onSession(session -> connection.recordings().promote(session, STAFF, 30));

        assertThat(end(connection).summary()).containsEntry("recording.started-by", "Staff");
        assertThat(connection.closed()).extracting(ClosedRecording::request).containsExactly(STAFF);
    }

    private static FileRecord.End end(RecordedConnection connection) throws IOException {
        return (FileRecord.End) connection.close().getLast();
    }

    private SaveReason saved(SaveReason reason, Consumer<RecordedConnection> during) throws Exception {
        return closed(savedFor(reason), during).reason();
    }

    private ClosedRecording closed(Map<String, String> recordings, Consumer<RecordedConnection> during)
            throws Exception {
        RecordedConnection connection = connection(recordings);
        connection.loginIntoPlay(Release.V26_4);
        during.accept(connection);
        connection.close();
        return connection.closed().getFirst();
    }

    private RecordedConnection connection(Map<String, String> recordings) {
        CheckRegistry registry = CheckRegistry.standard();
        RookConfig config = RookConfig.of(registry, recordings);
        Path each = folder.resolve(Integer.toString(connections++));
        return new RecordedConnection(each, Release.V26_4, new Codecs(Optional.empty()), new ConfigHolder(config));
    }

    private static Map<String, String> savedFor(SaveReason reason) {
        return Map.of("recordings.save", reason.word());
    }

    private static EventType<String> named(String kind) {
        return EventType.of(kind, Field.text("check", check -> check), Field.bool("disconnect", _ -> false));
    }

    private static Consumer<RecordedConnection> decision(String kind) {
        return connection -> connection.onPlayer(player -> player.recording().event(named(kind), "test", 10));
    }
}
