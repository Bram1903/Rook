/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.limit;

import ac.rook.core.recording.session.summary.SessionReasons;
import ac.rook.core.recording.writer.RecordingOutput;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.TimeUnit;

public final class SessionLimit {

    public static final long MAX_BYTES = 128L << 20;
    public static final String FULL = "reached 128 MiB";
    public static final long MAX_NANOS = TimeUnit.HOURS.toNanos(12);

    public static final long AFTER_DETECTION_NANOS = TimeUnit.MINUTES.toNanos(1);
    private static final long NOT_REACHED = Long.MIN_VALUE;

    private long reachedNanos = NOT_REACHED;

    @Nullable
    public String reached(long nanos, long lastDetectionNanos, long openedNanos, RecordingOutput output) {
        String limit = limitReached(nanos, openedNanos, output);
        if (limit == null) {
            return writeFailed(output);
        }
        if (reachedNanos == NOT_REACHED) {
            reachedNanos = nanos;
        }
        if (minuteSinceDetection(nanos, lastDetectionNanos)) {
            return limit;
        }
        return writeFailed(output);
    }

    private static @Nullable String limitReached(long nanos, long openedNanos, RecordingOutput output) {
        if (nanos - openedNanos >= MAX_NANOS) {
            return "reached 12 hours";
        }
        if (output.written() >= MAX_BYTES) {
            return FULL;
        }
        return null;
    }

    private boolean minuteSinceDetection(long nanos, long lastDetectionNanos) {
        if (lastDetectionNanos == SessionReasons.NEVER) {
            return true;
        }
        long since = Math.min(lastDetectionNanos, reachedNanos);
        return nanos - since >= AFTER_DETECTION_NANOS;
    }

    private static @Nullable String writeFailed(RecordingOutput output) {
        return output.failed() ? "write failed" : null;
    }
}
