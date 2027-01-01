/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the MIT License. See LICENSE in the rook-api directory of the Rook repository.
 */
package ac.rook.api.recording.entry.internal;

import ac.rook.api.recording.entry.RookFlagEntry;
import org.jetbrains.annotations.ApiStatus;

import java.util.Map;
import java.util.Objects;

@ApiStatus.Internal
public final class FlagEntryBuilder extends EntryBuilder<RookFlagEntry.Builder> implements RookFlagEntry.Builder {

    private final String check;
    private int violations = 1;
    private String details = "";

    public FlagEntryBuilder(String check) {
        this.check = named(check);
    }

    @Override
    RookFlagEntry.Builder self() {
        return this;
    }

    @Override
    public RookFlagEntry.Builder violations(int violations) {
        if (violations < 1) {
            throw new IllegalArgumentException("There must be at least 1 violation: " + violations);
        }
        this.violations = violations;
        return this;
    }

    @Override
    public RookFlagEntry.Builder details(String details) {
        this.details = cut(Objects.requireNonNull(details, "details"));
        return this;
    }

    @Override
    public RookFlagEntry build() {
        return new Entry(check, violations, details, source(), data());
    }

    private record Entry(String check, int violations, String details, String source, Map<String, String> data)
            implements RookFlagEntry {}
}
