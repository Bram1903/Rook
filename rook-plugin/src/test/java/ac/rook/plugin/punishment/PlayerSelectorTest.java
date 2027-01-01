/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PlayerSelectorTest {

    // Entity.UUID is four ints, the highest first
    @Test
    void selectsAPlayerByTheNumbersOfTheirUniqueId() {
        assertThat(PlayerSelector.of(UUID.fromString("d55e6c80-1a90-37c0-8bbf-31bcef2756ac")))
                .isEqualTo("@a[nbt={UUID:[I;-715232128,445659072,-1950404164,-282634580]},limit=1]");
    }
}
