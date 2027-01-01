/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.entry.internal;

import ac.rook.api.recording.entry.RookRecordingEntry;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

abstract class EntryBuilder<B extends RookRecordingEntry.Builder<B>> implements RookRecordingEntry.Builder<B> {

    private final Map<String, String> data = new LinkedHashMap<>();
    private String source = "";

    abstract B self();

    @Override
    public B source(String source) {
        this.source = cut(Objects.requireNonNull(source, "source"));
        return self();
    }

    @Override
    public B data(String key, String value) {
        String cutKey = cut(Objects.requireNonNull(key, "key"));
        if (data.size() == RookRecordingEntry.MAX_DATA && !data.containsKey(cutKey)) {
            throw new IllegalArgumentException("An entry can have at most " + RookRecordingEntry.MAX_DATA + " values");
        }
        data.put(cutKey, cut(Objects.requireNonNull(value, "value")));
        return self();
    }

    String source() {
        return source;
    }

    Map<String, String> data() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(data));
    }

    static String cut(String text) {
        return text.length() <= RookRecordingEntry.MAX_LENGTH ? text : text.substring(0, RookRecordingEntry.MAX_LENGTH);
    }

    static String named(String name) {
        if (name.isBlank()) {
            throw new IllegalArgumentException("An entry needs a name");
        }
        return cut(name);
    }
}
