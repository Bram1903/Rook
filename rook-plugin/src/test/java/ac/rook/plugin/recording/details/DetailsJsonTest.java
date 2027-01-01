/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.recording.details;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class DetailsJsonTest {

    private static final RecordingName NAME =
            RecordingName.of("20261219-100000-Steve-0a1b2c3d-punished").orElseThrow();

    @Test
    void whatIsNoDetailsIsDamagedAndNeverFails() {
        for (String written :
                List.of("", "null", "[]", "{}", "{\"uuid\":[]}", "{\"entries\":1}", "[".repeat(1 << 20))) {
            assertThat(read(written))
                    .as(written.substring(0, Math.min(20, written.length())))
                    .isEmpty();
        }
    }

    @Test
    void aTextNoRookWritesIsLeftOut() {
        String json = "{\"uuid\":\"%s\",\"bytes\":5,\"entries\":{\"server.name\":\"%s\",\"player.name\":\"Steve\"}}"
                .formatted(new UUID(1, 1), "a".repeat(5000));

        RecordingDetails details = read(json).orElseThrow();

        assertThat(details.server()).isEmpty();
        assertThat(details.player()).isEqualTo("Steve");
    }

    private static Optional<RecordingDetails> read(String json) {
        return DetailsJson.read(NAME, RecordingKind.AUTOMATIC, json.getBytes(StandardCharsets.UTF_8));
    }
}
