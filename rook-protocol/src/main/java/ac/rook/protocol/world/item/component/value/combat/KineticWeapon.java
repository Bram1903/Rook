/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.combat;

import ac.rook.protocol.world.sound.SoundEvent;
import org.jspecify.annotations.Nullable;

public record KineticWeapon(
        int contactCooldownTicks,
        int delayTicks,
        @Nullable Condition dismountConditions,
        @Nullable Condition knockbackConditions,
        @Nullable Condition damageConditions,
        float forwardMovement,
        float damageMultiplier,
        @Nullable SoundEvent sound,
        @Nullable SoundEvent hitSound) {
    public record Condition(int maxDurationTicks, float minSpeed, float minRelativeSpeed) {}
}
