/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file;

import java.util.LinkedHashMap;
import java.util.SequencedMap;

public final class FileEntries {

    private static final String START = "clock.nano";
    private static final String END = "end.nano";
    private static final String REASON = "end.reason";

    private FileEntries() {}

    public static SequencedMap<String, String> of(FileRecord.Header header) {
        SequencedMap<String, String> entries = new LinkedHashMap<>(header.entries());
        entries.put(START, Long.toString(header.nanos()));
        return entries;
    }

    public static SequencedMap<String, String> of(FileRecord.End end) {
        SequencedMap<String, String> entries = new LinkedHashMap<>();
        entries.put(END, Long.toString(end.nanos()));
        entries.put(REASON, end.reason());
        entries.putAll(end.summary());
        return entries;
    }

    public static FileRecord.Header header(SequencedMap<String, String> entries) {
        return new FileRecord.Header(Long.parseLong(entries.get(START)), entries);
    }

    public static FileRecord.End end(SequencedMap<String, String> entries) {
        SequencedMap<String, String> summary = new LinkedHashMap<>(entries);
        long nanos = Long.parseLong(summary.remove(END));
        String reason = summary.remove(REASON);
        return new FileRecord.End(nanos, reason, summary);
    }
}
