/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.combat;

public record AttackRange(
        float minReach,
        float maxReach,
        float minCreativeReach,
        float maxCreativeReach,
        float hitboxMargin,
        float mobFactor) {
    public static AttackRange of(
            float minReach,
            float maxReach,
            float minCreativeReach,
            float maxCreativeReach,
            float hitboxMargin,
            float mobFactor) {
        return new AttackRange(minReach, maxReach, minCreativeReach, maxCreativeReach, hitboxMargin, mobFactor);
    }
}
