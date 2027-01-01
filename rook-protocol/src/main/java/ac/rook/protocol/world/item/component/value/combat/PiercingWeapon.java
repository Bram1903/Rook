/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.combat;

import ac.rook.protocol.world.sound.SoundEvent;
import org.jspecify.annotations.Nullable;

public record PiercingWeapon(
        boolean dealsKnockback,
        boolean dismounts,
        @Nullable SoundEvent sound,
        @Nullable SoundEvent hitSound) {}
