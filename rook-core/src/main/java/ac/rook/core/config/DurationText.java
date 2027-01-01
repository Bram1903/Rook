/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config;

import java.time.Duration;
import java.time.temporal.ChronoUnit;

public final class DurationText {

    private static final long ALMOST_SECOND_NANOS = 999_999_999;

    private DurationText() {}

    public static String text(Duration duration) {
        String text = part(duration.toDaysPart(), "d")
                + part(duration.toHoursPart(), "h")
                + part(duration.toMinutesPart(), "m")
                + part(duration.toSecondsPart(), "s");
        return text.isEmpty() ? "0s" : text;
    }

    public static String roundedUp(Duration duration) {
        return text(duration.plusNanos(ALMOST_SECOND_NANOS).truncatedTo(ChronoUnit.SECONDS));
    }

    private static String part(long number, String unit) {
        return number == 0 ? "" : number + unit;
    }
}
