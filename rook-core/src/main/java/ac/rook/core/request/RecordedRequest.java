/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.request;

import ac.rook.core.recording.event.EventFields;
import org.jspecify.annotations.Nullable;

import java.time.Duration;

public record RecordedRequest(
        String plugin, String reason, @Nullable Duration duration) {

    static final long UNTIL_ENDED = 0;

    public static RecordedRequest read(EventFields fields) {
        long millis = fields.number("millis");
        return new RecordedRequest(
                fields.text("plugin"), fields.text("reason"), millis == UNTIL_ENDED ? null : Duration.ofMillis(millis));
    }
}
