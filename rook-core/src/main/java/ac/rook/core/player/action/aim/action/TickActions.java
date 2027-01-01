/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.action;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.target.TargetPosition;
import ac.rook.core.player.action.attack.hit.EntityHits;
import ac.rook.core.player.action.block.hit.BlockHit;
import ac.rook.core.player.action.block.hit.BlockHits;
import ac.rook.core.player.action.combat.Combat;
import ac.rook.core.player.action.use.ItemUses;
import ac.rook.core.player.replica.movement.input.Keys;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.item.ItemType;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

// what the player did in one of the client's ticks, beside rotating
@Getter
public final class TickActions {

    private final TargetPosition clickedBlock = new TargetPosition();

    private boolean attacked;
    private int attackedEntity; // the last one of the tick, Combat.NO_TARGET without one or where it was cancelled
    private boolean usedItem;
    private boolean usedItemOnBlock;
    private @Nullable ItemType itemType;
    private boolean releasedItem;
    private boolean startedBreaking;
    private boolean moving;
    private double moveYaw;

    public void set(RookPlayer player, PossiblePosition eyes) {
        EntityHits attacks = player.attacks();
        attacked = attacks.sent() > 0;
        attackedEntity = attacks.count() > 0 ? attacks.get(attacks.count() - 1).targetId() : Combat.NO_TARGET;
        ItemUses uses = player.itemUses();
        usedItem = uses.usedInAir();
        usedItemOnBlock = player.blockHits().anyUse();
        itemType = uses.type();
        releasedItem = uses.released();
        setBlock(player.blockHits(), eyes);
        setMove(player.keys(), player.positions().current().yaw());
    }

    private void setBlock(BlockHits hits, PossiblePosition eyes) {
        startedBreaking = false;
        clickedBlock.clear();
        for (int index = 0; index < hits.count(); index++) {
            BlockHit hit = hits.get(index);
            if (hit.kind() == BlockHit.Kind.STOP_DESTROY) {
                continue;
            }
            startedBreaking |= hit.kind() == BlockHit.Kind.START_DESTROY;
            clickedBlock.setBlock(hit.x(), hit.y(), hit.z(), eyes);
        }
    }

    // ClientInput.moveVector, rotated as Entity.getInputVector does
    private void setMove(Keys keys, float yaw) {
        Input input = keys.possible(0);
        int forward = axis(input.forward(), input.backward());
        int right = axis(input.right(), input.left());
        moving = keys.possibleCount() == 1 && (forward != 0 || right != 0);
        moveYaw = moving ? yaw + Math.toDegrees(Math.atan2(right, forward)) : 0.0;
    }

    private static int axis(boolean positive, boolean negative) {
        return (positive ? 1 : 0) - (negative ? 1 : 0);
    }
}
