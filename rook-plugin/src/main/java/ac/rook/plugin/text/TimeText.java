/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

// a moment as staff read it, in the time zone of the server
public final class TimeText {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm").withZone(ZoneId.systemDefault());

    private TimeText() {}

    public static String of(Instant time) {
        return TIME.format(time);
    }
}
