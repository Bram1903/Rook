/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.blocking;

import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.damage.DamageType;
import org.jspecify.annotations.Nullable;

public record DamageReduction(
        float horizontalBlockingAngle, @Nullable HolderSet<DamageType> type, float base, float factor) {
    public static DamageReduction of(float base, float factor) {
        return new DamageReduction(90.0F, null, base, factor);
    }
}
