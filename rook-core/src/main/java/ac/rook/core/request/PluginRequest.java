/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.request;

import ac.rook.core.recording.event.EventType;
import ac.rook.core.recording.event.Field;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Getter
public abstract class PluginRequest {

    public static final long UNTIL_ENDED = Long.MAX_VALUE;

    private final Requester requester;
    private final String reason;
    private final long millis;
    private int id;

    @Getter(AccessLevel.NONE)
    private volatile long endNanos = UNTIL_ENDED;

    private volatile boolean ended;

    protected PluginRequest(Requester requester, String reason, @Nullable Duration duration) {
        this.requester = requester;
        this.reason = reason;
        this.millis = duration == null ? UNTIL_ENDED : Math.max(1, TimeUnit.MILLISECONDS.convert(duration));
    }

    @SafeVarargs
    protected static <R extends PluginRequest> EventType<R> type(String name, Field<R>... extra) {
        List<Field<R>> fields = new ArrayList<>();
        fields.add(Field.number("id", PluginRequest::id));
        fields.add(Field.text("plugin", request -> request.requester().name()));
        fields.add(Field.text("reason", PluginRequest::reason));
        fields.add(Field.number("millis", PluginRequest::recordedMillis));
        for (Field<R> field : extra) {
            fields.add(field);
        }
        return EventType.of(name, fields);
    }

    private long recordedMillis() {
        return millis == UNTIL_ENDED ? RecordedRequest.UNTIL_ENDED : millis;
    }

    public boolean active(long nanos) {
        return !ended && nanos < endNanos;
    }

    public long remainingNanos(long nanos) {
        if (!active(nanos)) {
            return 0;
        }
        return endNanos == UNTIL_ENDED ? durationNanos() : endNanos - nanos;
    }

    private long durationNanos() {
        return TimeUnit.MILLISECONDS.toNanos(millis);
    }

    public void end() {
        ended = true;
    }

    void start(int id, long nanos) {
        this.id = id;
        long end = nanos + durationNanos();
        boolean overflows = end < nanos;
        endNanos = millis == UNTIL_ENDED || overflows ? UNTIL_ENDED : end;
    }
}
