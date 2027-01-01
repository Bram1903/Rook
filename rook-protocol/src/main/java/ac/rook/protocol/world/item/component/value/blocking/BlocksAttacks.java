/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.blocking;

import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.damage.DamageType;
import ac.rook.protocol.world.sound.SoundEvent;
import org.jspecify.annotations.Nullable;

import java.util.List;

public record BlocksAttacks(
        float blockDelaySeconds,
        float disableCooldownScale,
        List<DamageReduction> damageReductions,
        ItemDamageFunction itemDamage,
        @Nullable HolderSet<DamageType> bypassedBy,
        @Nullable SoundEvent blockSound,
        @Nullable SoundEvent disableSound) {
    private static final List<DamageReduction> REDUCTIONS = List.of(DamageReduction.of(0.0F, 1.0F));

    public BlocksAttacks {
        damageReductions = List.copyOf(damageReductions);
    }
}
