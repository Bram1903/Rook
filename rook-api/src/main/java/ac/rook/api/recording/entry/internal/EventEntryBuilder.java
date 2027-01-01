/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.entry.internal;

import ac.rook.api.recording.entry.RookEventEntry;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;
import java.util.Objects;

@ApiStatus.Internal
public final class EventEntryBuilder extends EntryBuilder<RookEventEntry.Builder> implements RookEventEntry.Builder {

    private final String name;
    private String details = "";
    private boolean hidden;

    public EventEntryBuilder(String name) {
        this.name = named(name);
    }

    @Override
    RookEventEntry.Builder self() {
        return this;
    }

    @Override
    public RookEventEntry.Builder details(String details) {
        this.details = cut(Objects.requireNonNull(details, "details"));
        return this;
    }

    @Override
    public RookEventEntry.Builder hidden() {
        this.hidden = true;
        return this;
    }

    @Override
    public RookEventEntry build() {
        return new Entry(name, details, hidden, source(), data());
    }

    private record Entry(String name, String details, boolean hidden, String source, Map<String, String> data)
            implements RookEventEntry {}
}
