/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.file;

import java.util.Map;

// a file counts time in steps, whose length is in its header
public record FileClock(long step) {

    public static final String STEP = "clock.step";

    public FileClock {
        if (step <= 0) {
            throw new IllegalArgumentException("A clock in steps of " + step + " ns");
        }
    }

    public static FileClock of(Map<String, String> header) {
        return new FileClock(Long.parseLong(header.getOrDefault(STEP, "1")));
    }

    public long steps(long nanos) {
        if (nanos % step != 0) {
            throw new IllegalStateException(nanos + " ns is not in steps of " + step);
        }
        return nanos / step;
    }

    public long nanos(long steps) {
        return steps * step;
    }
}
