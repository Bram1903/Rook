/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.fluid;

import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.collision.fluid.flow.FluidContact;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import lombok.Getter;

@Getter
public final class Fluids {

    private final FluidContact water = new FluidContact();
    private final FluidContact lava = new FluidContact();

    // LivingEntity.checkFallDamage, behind each move that did not start in water
    public static boolean waterMeasuredAfterMove(Protocol protocol) {
        return protocol.isBefore(Release.V26_4);
    }

    // LivingEntity.checkFallDamage, which measures only water again up to 1.21.11, and nothing from 26.4
    public static boolean allMeasuredAfterMove(Protocol protocol) {
        return protocol.isAtLeast(Release.V26_1) && protocol.isBefore(Release.V26_4);
    }

    public void clear() {
        water.clear();
        lava.clear();
    }

    // Entity.move of a block or a shell, ahead of the Entity.baseTick that looks at the fluids
    public void pushed(Displacement push) {
        water.pushed(push);
        lava.pushed(push);
    }

    void mayNotTouch() {
        water.mayNotTouch();
        lava.mayNotTouch();
    }
}
