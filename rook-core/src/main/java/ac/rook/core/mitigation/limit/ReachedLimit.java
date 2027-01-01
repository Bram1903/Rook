/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.limit;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;

import java.util.concurrent.TimeUnit;

public record ReachedLimit(Limit limit, double value, double max, String details) {

    public static final EventType<ReachedLimit> TYPE = type("limit");
    public static final EventType<ReachedLimit> DISCONNECT = type("disconnect");

    public ReachedLimit(Limit limit, double value, double max) {
        this(limit, value, max, "");
    }

    public static ReachedLimit ofNanos(Limit limit, long nanos, long max, String details) {
        return new ReachedLimit(
                limit, TimeUnit.NANOSECONDS.toMillis(nanos), TimeUnit.NANOSECONDS.toMillis(max), details);
    }

    private static EventType<ReachedLimit> type(String name) {
        return EventType.of(
                name,
                Field.text("limit", reached -> reached.limit().key()),
                Field.decimal("value", ReachedLimit::value),
                Field.decimal("most", ReachedLimit::max),
                Field.text("details", ReachedLimit::details));
    }
}
