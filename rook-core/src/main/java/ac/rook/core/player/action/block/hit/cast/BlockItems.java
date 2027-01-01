/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit.cast;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;

import java.util.Set;

// BlockItem.useOn places its block or fails, and Minecraft.startUseItem tries nothing behind either
public final class BlockItems {

    private static final Set<ItemType> PLACED_ON_FLUID =
            Set.of(ItemType.LILY_PAD, ItemType.FROGSPAWN); // PlaceOnWaterBlockItem.useOn passes

    private final RookPlayer player;

    public BlockItems(RookPlayer player) {
        this.player = player;
    }

    public boolean endsUse(InteractionHand hand) {
        SlotContents contents = player.inventory().itemInHand(hand);
        boolean passes = contents.predicted()
                || player.gameMode().is(GameMode.ADVENTURE).canBeTrue() // ItemStack.useOn
                || player.gameMode().is(GameMode.SPECTATOR).canBeTrue();
        for (int index = 0; index < contents.possibleCount() && !passes; index++) {
            passes = passes(contents.possible(index));
        }
        return !passes;
    }

    // MultiPlayerGameMode.performUseItemOn
    private boolean passes(ItemStack stack) {
        return stack.isEmpty()
                || PLACED_ON_FLUID.contains(stack.type())
                || player.user().data().placedBlocks(stack.type()).isEmpty()
                || player.inventory().cooldowns().isOnCooldown(stack).canBeTrue();
    }
}
