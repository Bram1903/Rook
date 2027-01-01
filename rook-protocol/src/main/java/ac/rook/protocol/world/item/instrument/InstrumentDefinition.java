/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.instrument;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.world.sound.SoundEvent;
import org.jspecify.annotations.Nullable;

public record InstrumentDefinition(
        SoundEvent sound,
        float useDuration,
        float range,
        int durabilityDamage,
        @Nullable Text description) {
    public static InstrumentDefinition of(SoundEvent sound, float useDuration, float range) {
        return new InstrumentDefinition(sound, useDuration, range, 0, null);
    }

    public InstrumentDefinition withDurabilityDamage(int durabilityDamage) {
        return new InstrumentDefinition(sound, useDuration, range, durabilityDamage, description);
    }

    public InstrumentDefinition withDescription(@Nullable Text description) {
        return new InstrumentDefinition(sound, useDuration, range, durabilityDamage, description);
    }
}
