/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig.progress;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.progress.speed.Bound;
import ac.rook.core.player.action.block.dig.progress.speed.MiningSpeed;
import ac.rook.core.player.action.block.dig.progress.speed.PossibleModifiers;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.state.TriState;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.level.material.Fluid;

import java.util.List;

final class DestroyProgress {

    private final ProtocolUser user;
    private final MiningSpeed speed;
    private final PossibleModifiers max;
    private final PossibleModifiers min;

    DestroyProgress(RookPlayer player) {
        this.user = player.user();
        this.speed = new MiningSpeed(player.user().protocol());
        this.max = new PossibleModifiers(Bound.MAX, player.attributes(), player.effects());
        this.min = new PossibleModifiers(Bound.MIN, player.attributes(), player.effects());
    }

    float maxProgress(List<ItemStack> stacks, List<BlockState> states, boolean onGround, TriState eyeInWater) {
        max.at(onGround, eyeInWater);
        float greatest = 0.0F;
        for (int state = 0; state < states.size(); state++) {
            for (int stack = 0; stack < stacks.size(); stack++) {
                float progress = speed.progress(user.data(), stacks.get(stack), states.get(state), max);
                if (progress > greatest) {
                    greatest = progress;
                }
            }
        }
        return greatest;
    }

    // MultiPlayerGameMode.startDestroyBlock, whose block is air right behind it
    boolean breaksInstantly(SlotContents hand, List<BlockState> states, boolean onGround, TriState eyeInWater) {
        if (hand.predicted() || states.isEmpty()) {
            return false;
        }
        min.at(onGround, eyeInWater);
        for (int state = 0; state < states.size(); state++) {
            if (!states.get(state).fluidState().type().equals(Fluid.EMPTY)) {
                return false;
            }
            for (int stack = 0; stack < hand.possibleCount(); stack++) {
                ItemStack tool = hand.possible(stack);
                float progress = speed.progress(user.data(), tool, states.get(state), min);
                if (!(progress >= 1.0F) || tool.type().equals(ItemType.DEBUG_STICK)) { // DebugStickItem breaks none
                    return false;
                }
            }
        }
        return true;
    }
}
