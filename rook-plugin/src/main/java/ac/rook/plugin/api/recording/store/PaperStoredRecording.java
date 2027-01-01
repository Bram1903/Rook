/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.recording.store;

import ac.rook.api.recording.RookRecordingLabel;
import ac.rook.api.recording.RookRecordingSaveReason;
import ac.rook.api.recording.store.RookStoredRecording;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.session.summary.SessionSummary;
import ac.rook.plugin.recording.details.RecordingDetails;
import ac.rook.plugin.recording.details.RecordingId;
import ac.rook.plugin.recording.details.RecordingKind;
import ac.rook.plugin.recording.details.RecordingName;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.Set;
import java.util.UUID;

public record PaperStoredRecording(RecordingDetails details) implements RookStoredRecording {

    private static final String ID = "id";
    private static final String REQUESTED = "requested";
    private static final String SAVED_AS = "saved-as";
    private static final String BYTES = "bytes";
    private static final String START = "start";
    private static final String PLAYER_ID = "player.uuid";
    private static final String PLAYER_NAME = "player.name";

    public static PaperStoredRecording of(Map<String, String> data) {
        RecordingName name = RecordingName.of(required(data, ID))
                .orElseThrow(() -> new IllegalArgumentException("Invalid recording id: " + data.get(ID)));
        RecordingKind kind = Boolean.parseBoolean(data.get(REQUESTED)) ? RecordingKind.MANUAL : RecordingKind.AUTOMATIC;
        RecordingId id = new RecordingId(name, kind, UUID.fromString(required(data, PLAYER_ID)));
        long bytes = Long.parseLong(required(data, BYTES));
        SequencedMap<String, String> entries = new LinkedHashMap<>(data);
        entries.keySet().removeAll(Set.of(ID, REQUESTED, SAVED_AS, BYTES, START, PLAYER_ID));

        return new PaperStoredRecording(new RecordingDetails(id, bytes, entries));
    }

    // a plugin has no other than those of Rook
    static RecordingDetails details(RookStoredRecording recording) {
        if (recording instanceof PaperStoredRecording(RecordingDetails details)) {
            return details;
        }
        throw new IllegalArgumentException("Not a Rook recording: " + recording);
    }

    @Override
    public Map<String, String> data() {
        SequencedMap<String, String> data = new LinkedHashMap<>();
        data.put(ID, id());
        data.put(PLAYER_ID, playerId().toString());
        data.put(PLAYER_NAME, playerName());
        data.put(START, start().toString());
        data.put(BYTES, Long.toString(bytes()));
        data.put(REQUESTED, Boolean.toString(details.manual()));
        data.put(SAVED_AS, details.name().word());
        details.entries().forEach(data::putIfAbsent);
        return Collections.unmodifiableMap(data);
    }

    @Override
    public String id() {
        return details.name().text();
    }

    @Override
    public UUID playerId() {
        return details.uniqueId();
    }

    @Override
    public String playerName() {
        return details.player();
    }

    @Override
    public Optional<String> server() {
        return details.server();
    }

    @Override
    public Instant start() {
        return details.start();
    }

    @Override
    public Optional<Duration> length() {
        return details.length();
    }

    @Override
    public long bytes() {
        return details.bytes();
    }

    @Override
    public Optional<RookRecordingSaveReason> reason() {
        return details.manual()
                ? Optional.of(RookRecordingSaveReason.LABELLED)
                : savedAs(RookRecordingSaveReason.values());
    }

    @Override
    public Optional<RookRecordingLabel> label() {
        return details.manual() ? savedAs(RookRecordingLabel.values()) : Optional.empty();
    }

    @Override
    public Optional<String> startedBy() {
        return details.startedBy();
    }

    @Override
    public Optional<String> savedBy() {
        return details.pluginSave().map(PluginSave::plugin);
    }

    @Override
    public Optional<String> savedFor() {
        return details.pluginSave().map(PluginSave::reason);
    }

    @Override
    public Map<String, Integer> flags() {
        return details.summary().map(SessionSummary::flags).orElse(Map.of());
    }

    @Override
    public int mitigations() {
        return details.summary().map(SessionSummary::mitigations).orElse(0);
    }

    @Override
    public int punishments() {
        return details.summary().map(SessionSummary::punishments).orElse(0);
    }

    @Override
    public String toString() {
        return "RookStoredRecording[" + id() + "]";
    }

    // empty where a newer Rook has more of them
    private <E extends Enum<E>> Optional<E> savedAs(E[] constants) {
        String word = details.name().word();
        return Arrays.stream(constants)
                .filter(constant -> constant.name().equalsIgnoreCase(word))
                .findFirst();
    }

    private static String required(Map<String, String> data, String key) {
        String value = data.get(key);
        if (value == null) {
            throw new IllegalArgumentException("No " + key + " in the data of a recording");
        }
        return value;
    }
}
