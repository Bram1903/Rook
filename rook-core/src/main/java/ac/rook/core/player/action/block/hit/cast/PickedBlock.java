/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit.cast;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.pick.Pick;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.item.component.DataComponentType;

import java.util.function.Predicate;

public final class PickedBlock {

    private final RookPlayer player;
    private final Pick pick;
    private final BlockHitReasons reasons;

    public PickedBlock(RookPlayer player, Pick pick, BlockHitReasons reasons) {
        this.player = player;
        this.pick = pick;
        this.reasons = reasons;
    }

    public boolean certain() {
        return certainly(_ -> true);
    }

    boolean certainly(Predicate<BlockPosition> condition) {
        if (!pickKnown()) {
            return false;
        }
        double range = player.attributes().min(Attribute.BLOCK_INTERACTION_RANGE);
        pick.look(player.ticks().count());
        for (int aim = 0; aim < pick.aims(); aim++) {
            if (!pick.certainlyAtBlock(aim, range, condition)) {
                return false;
            }
        }
        return pick.aims() > 0;
    }

    private boolean pickKnown() {
        return player.vehicle().riding().isFalse()
                && reasons.atPick() == null
                && reasons.atLook() == null
                && player.inventory().hotbarHas(DataComponentType.ATTACK_RANGE).isFalse();
    }
}
