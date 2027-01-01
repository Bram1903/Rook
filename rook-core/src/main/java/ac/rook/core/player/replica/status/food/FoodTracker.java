/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.status.food;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.inventory.use.UsableItems;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.entity.event.EntityEvent;
import ac.rook.protocol.packet.play.clientbound.player.SetHealth;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.entity.player.input.Input;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.consume.FoodProperties;

import java.util.List;

public final class FoodTracker {

    private static final int SLICE_OF_CAKE = 2; // CakeBlock.eat

    private final RookPlayer player;
    private final Food food;
    private final EatenFood eatenFood;

    public FoodTracker(RookPlayer player) {
        this.player = player;
        this.food = player.food();
        this.eatenFood = food.eatenFood();
    }

    public void setHealth(SetHealth packet, AfterContext context) {
        if (!context.cancelled()) {
            write(packet.food());
        }
    }

    public void newPlayer(AfterContext context) {
        if (!context.cancelled()) {
            write(Food.FULL);
        }
    }

    // Consumable.startConsuming
    public void useItem(UseItem packet) {
        SlotContents hand = player.inventory().usingItem().stacks(packet.hand());
        int max = 0;
        for (int index = 0; index < hand.possibleCount(); index++) {
            ItemStack stack = hand.possible(index);
            if (UsableItems.consumedInstantly(stack)) {
                max = Math.max(max, nutrition(stack));
            }
        }
        eatenFood.eat(max);
    }

    // ServerPlayerGameMode.useItemOn: the main hand alone uses the block itself, and no player who sneaks with an item
    public void useItemOn(UseItemOn packet) {
        boolean usesItem = player.keys().down(Input::shift).isTrue() && holdsItem();
        if (!usesItem
                && InteractionHand.MAIN_HAND.equals(packet.hand())
                && mayBeCake(player.world().block(packet.x(), packet.y(), packet.z()))) {
            eatenFood.eat(SLICE_OF_CAKE);
        }
    }

    // Player.handleEntityEvent, completeUsingItem
    public void entityEvent(EntityEvent packet, AfterContext context) {
        boolean ended = EntityEvent.Type.USE_ITEM_COMPLETE.equals(packet.event());
        if (ended && player.isOwn(packet.entityId(), context)) {
            player.transactions().queueToPrePing(() -> eatenFood.eat(maxHandNutrition()));
        }
    }

    private void write(int level) {
        food.level().set(level);
        eatenFood.overwrite();
    }

    private static boolean mayBeCake(PossibleBlock block) {
        return switch (block) {
            case PossibleBlock.Certain(BlockState state) -> isCake(state.type());
            case PossibleBlock.Either(BlockState first, BlockState second) ->
                isCake(first.type()) || isCake(second.type());
            case PossibleBlock.Unknown(List<BlockSummary> oneOf) -> oneOf == null || mayBeCake(oneOf);
        };
    }

    private static boolean mayBeCake(List<BlockSummary> oneOf) {
        for (BlockSummary block : oneOf) {
            if (isCake(block.type())) {
                return true;
            }
        }
        return false;
    }

    // CakeBlock, CandleCakeBlock.useWithoutItem
    private static boolean isCake(BlockType type) {
        return BlockType.CAKE.equals(type) || type.identifier().path().endsWith("candle_cake");
    }

    private boolean holdsItem() {
        UsingItem usingItem = player.inventory().usingItem();
        return usingItem.stacks(InteractionHand.MAIN_HAND).isEmpty().isFalse()
                || usingItem.stacks(InteractionHand.OFF_HAND).isEmpty().isFalse();
    }

    private int maxHandNutrition() {
        UsingItem usingItem = player.inventory().usingItem();
        return Math.max(
                maxNutrition(usingItem.stacks(InteractionHand.MAIN_HAND)),
                maxNutrition(usingItem.stacks(InteractionHand.OFF_HAND)));
    }

    private static int maxNutrition(SlotContents hand) {
        int max = 0;
        for (int index = 0; index < hand.possibleCount(); index++) {
            max = Math.max(max, nutrition(hand.possible(index)));
        }
        return max;
    }

    private static int nutrition(ItemStack stack) {
        FoodProperties food = stack.get(DataComponentType.FOOD);
        return food == null ? 0 : food.nutrition();
    }
}
