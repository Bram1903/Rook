/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.replay.alert;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ReplayTime {

    private static final Pattern TYPED = Pattern.compile("(?:(\\d{1,4}):)?(\\d{1,5})");

    private ReplayTime() {}

    // minutes and seconds, or seconds alone
    public static Optional<Duration> read(String typed) {
        Matcher time = TYPED.matcher(typed);
        if (!time.matches()) {
            return Optional.empty();
        }
        long minutes = time.group(1) != null ? Long.parseLong(time.group(1)) : 0;
        return Optional.of(Duration.ofMinutes(minutes).plusSeconds(Long.parseLong(time.group(2))));
    }

    public static String text(long nanos) {
        Duration time = Duration.ofNanos(nanos);
        return String.format(Locale.ROOT, "%d:%02d", time.toMinutes(), time.toSecondsPart());
    }
}
