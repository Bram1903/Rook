/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.sound;

import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.RegistryEntry;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public record SoundEvent(Identifier identifier, @Nullable Float fixedRange) implements RegistryEntry, SoundEvents {
    public static SoundEvent of(Identifier identifier) {
        return new SoundEvent(identifier, null);
    }

    public SoundEvent withFixedRange(@Nullable Float fixedRange) {
        return Objects.equals(fixedRange, this.fixedRange) ? this : new SoundEvent(identifier, fixedRange);
    }

    @Override
    public String toString() {
        return fixedRange == null ? identifier.toString() : identifier + " within " + fixedRange;
    }
}
