/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit.cast;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.Dig;
import ac.rook.core.player.client.tick.order.EmptySwings;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.entity.player.mode.GameMode;

// Minecraft.startAttack sends a start for the block it swings at, continueAttack only once its delay is over
public final class SwingPick {

    private final RookPlayer player;
    private final PickedBlock pickedBlock;

    public SwingPick(RookPlayer player, PickedBlock pickedBlock) {
        this.player = player;
        this.pickedBlock = pickedBlock;
    }

    public int unstartedSwings() {
        EmptySwings swings = player.tickOrder().emptySwings();
        if (swings.withPlacement()) {
            player.dig().unsent().swingsOverDelay(1);
        }
        boolean onlySwung = swings.count() > 0 && !swings.afterAttack() && !swings.withPlacement();
        if (!onlySwung || !startsBreaks() || !pickedBlock.certainly(this::startsBreakOn)) {
            return 0;
        }
        return player.dig().unsent().swingsOverDelay(swings.count());
    }

    private boolean startsBreaks() {
        Dig dig = player.dig();
        return !dig.digging()
                && !dig.finishedThisTick()
                && player.gameMode().is(GameMode.SURVIVAL).isTrue()
                && !player.mayBeCreative();
    }

    private boolean startsBreakOn(BlockPosition block) {
        return !player.dig().unsent().mayBeOn(block.x(), block.y(), block.z());
    }
}
