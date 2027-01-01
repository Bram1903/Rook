/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.effect;

import ac.rook.protocol.world.effect.MobEffect;

import java.util.List;

public record SuspiciousStewEffects(List<Entry> effects) {
    public SuspiciousStewEffects {
        effects = List.copyOf(effects);
    }

    public record Entry(MobEffect effect, int duration) {
        public static Entry of(MobEffect effect, int duration) {
            return new Entry(effect, duration);
        }
    }
}
