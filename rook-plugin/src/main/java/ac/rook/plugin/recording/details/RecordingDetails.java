/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.details;

import ac.rook.core.recording.file.FileRecord;
import ac.rook.core.recording.file.read.RecordingEnds;
import ac.rook.core.recording.save.PluginSave;
import ac.rook.core.recording.session.summary.SessionEntries;
import ac.rook.core.recording.session.summary.SessionSummary;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.UUID;

// what a list shows of a saved recording. The entries are those of the recording itself, fewer where it is damaged
public record RecordingDetails(RecordingId id, long bytes, SequencedMap<String, String> entries) {

    // no value of Rook is as long, and a list shows them
    private static final int MAX_TEXT = 1024;

    static final String LENGTH = "length.nanos";
    static final String SHA256 = "file.sha256";
    static final String SERVER = "server.name";
    static final String START = "clock.wall";
    static final String PLAYER = "player.name";
    static final String STARTED_BY = SessionEntries.STARTED_BY;

    private static final List<String> SHOWN = List.of(
            PLAYER,
            "player.protocol",
            "player.releases",
            SERVER,
            "server.minecraft",
            "rook.version",
            START,
            STARTED_BY);

    public RecordingDetails {
        SequencedMap<String, String> shown = new LinkedHashMap<>(entries);
        shown.entrySet()
                .removeIf(entry -> entry.getKey().length() + entry.getValue().length() > MAX_TEXT);
        entries = Collections.unmodifiableSequencedMap(shown);
    }

    // as the first and the last record of the recording have them
    public static RecordingDetails of(RecordingId recording, long bytes, RecordingEnds ends) {
        SequencedMap<String, String> entries = new LinkedHashMap<>();
        ends.header().ifPresent(header -> addShown(header, entries));
        ends.end().ifPresent(end -> {
            ends.header().ifPresent(header -> entries.put(LENGTH, Long.toString(end.nanos() - header.nanos())));
            entries.putAll(end.summary());
        });
        return new RecordingDetails(recording, bytes, entries);
    }

    public RecordingName name() {
        return id.name();
    }

    public boolean manual() {
        return id.manual();
    }

    public UUID uniqueId() {
        return id.player();
    }

    public String player() {
        return entries.getOrDefault(PLAYER, name().player());
    }

    // to the millisecond, where the name has it to the second
    public Instant start() {
        try {
            return entry(START).map(Instant::parse).orElse(name().start());
        } catch (DateTimeParseException damaged) {
            return name().start();
        }
    }

    // empty for a recording that was cut off
    public Optional<Duration> length() {
        try {
            return entry(LENGTH).map(Long::parseLong).map(Duration::ofNanos);
        } catch (NumberFormatException damaged) {
            return Optional.empty();
        }
    }

    // empty for a recording without counts
    public Optional<SessionSummary> summary() {
        try {
            return SessionSummary.of(entries);
        } catch (NumberFormatException damaged) {
            return Optional.empty();
        }
    }

    public Optional<String> server() {
        return entry(SERVER);
    }

    public Optional<String> startedBy() {
        return entry(STARTED_BY);
    }

    // empty where the details were read again from the stored recording
    public Optional<String> sha256() {
        return entry(SHA256);
    }

    public RecordingDetails withSha256(String sha256) {
        return with(Map.of(SHA256, sha256));
    }

    public RecordingDetails withPluginSave(PluginSave save) {
        return with(save.entries());
    }

    // empty for one that was not saved by a plugin
    public Optional<PluginSave> pluginSave() {
        return PluginSave.of(entries);
    }

    private static void addShown(FileRecord.Header header, SequencedMap<String, String> entries) {
        for (String key : SHOWN) {
            String value = header.entries().get(key);
            if (value != null) {
                entries.put(key, value);
            }
        }
    }

    private RecordingDetails with(Map<String, String> more) {
        SequencedMap<String, String> with = new LinkedHashMap<>(entries);
        with.putAll(more);
        return new RecordingDetails(id, bytes, with);
    }

    private Optional<String> entry(String key) {
        return Optional.ofNullable(((Map<String, String>) entries).get(key));
    }
}
