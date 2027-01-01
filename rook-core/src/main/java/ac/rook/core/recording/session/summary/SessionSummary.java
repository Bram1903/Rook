/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.session.summary;

import ac.rook.core.recording.file.FileRecord;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;

// written with the end of a recording, so a list reads it without the rest
public record SessionSummary(Map<String, Integer> flags, int mitigations, int punishments) {

    private static final String MITIGATIONS = "summary.mitigations";
    private static final String PUNISHMENTS = "summary.punishments";
    private static final String FLAGS = "summary.flags.";

    public SessionSummary {
        flags = Collections.unmodifiableMap(new LinkedHashMap<>(flags));
    }

    public static Optional<SessionSummary> of(FileRecord.End end) {
        return of(end.summary());
    }

    public static Optional<SessionSummary> of(Map<String, String> entries) {
        if (!entries.containsKey(MITIGATIONS) || !entries.containsKey(PUNISHMENTS)) {
            return Optional.empty();
        }
        Map<String, Integer> flags = new LinkedHashMap<>();
        entries.forEach((key, value) -> {
            if (key.startsWith(FLAGS)) {
                flags.put(key.substring(FLAGS.length()), Integer.parseInt(value));
            }
        });
        return Optional.of(new SessionSummary(
                flags, Integer.parseInt(entries.get(MITIGATIONS)), Integer.parseInt(entries.get(PUNISHMENTS))));
    }

    public SequencedMap<String, String> entries() {
        SequencedMap<String, String> entries = new LinkedHashMap<>();
        entries.put(MITIGATIONS, Integer.toString(mitigations));
        entries.put(PUNISHMENTS, Integer.toString(punishments));
        flags.forEach((check, count) -> entries.put(FLAGS + check, Integer.toString(count)));
        return entries;
    }

    public int totalFlags() {
        return flags.values().stream().mapToInt(Integer::intValue).sum();
    }
}
