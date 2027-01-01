/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use.stack;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.core.player.replica.inventory.use.UsableItems;
import ac.rook.core.player.replica.inventory.use.UsingItem;
import ac.rook.core.state.SplitState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.effect.Potion;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.consume.UseRemainder;
import ac.rook.protocol.world.item.component.value.effect.PotionContents;
import ac.rook.protocol.world.item.component.value.equipment.Equippable;
import org.jspecify.annotations.Nullable;

import java.util.Set;
import java.util.function.Consumer;

public final class UseTracker {
    private static final Potion WATER = new Potion(Identifier.withDefaultNamespace("water"));

    private final InventoryMenu menu;
    private final SplitState<Integer> selectedSlot;
    private final GameData data;
    private final PacketWorld world;
    private final EquipmentSwap swap;
    private final AddedStack addedStack;
    private final UsedBucket usedBucket;
    private final MobFood mobFood;

    public UseTracker(RookPlayer player) {
        this.menu = player.inventory().menu();
        this.selectedSlot = player.inventory().selectedSlot().state();
        this.data = player.user().data();
        this.world = player.world();
        this.swap = new EquipmentSwap(player);
        this.addedStack = new AddedStack(player);
        this.usedBucket = new UsedBucket(data, addedStack);
        this.mobFood = new MobFood(player.user());
    }

    // Minecraft.startUseItem, which uses no empty hand
    public void startUseItem(UseItem packet) {
        if (InteractionHand.OFF_HAND.equals(packet.hand()) || selectedSlot.possibleCount() == 1) {
            changeHand(packet.hand(), Slot::notEmpty);
        }
    }

    // MultiPlayerGameMode.useItem: ItemStack.use, and the stack it returns put in the hand
    public void useItem(UseItem packet) {
        changeHand(packet.hand(), hand -> {
            swap.use(hand);
            addedStack.useInAir(hand);
            useInstantly(hand);
        });
    }

    // BucketItem.use, once its look is known
    public void useBucket(UseItem packet, Set<ItemType> mayLeave) {
        changeHand(packet.hand(), hand -> usedBucket.use(hand, mayLeave));
    }

    // MultiPlayerGameMode.performUseItemOn: the block's use with the item, else ItemStack.useOn
    public void useItemOn(UseItemOn packet) {
        PossibleBlock clicked = world.block(packet.x(), packet.y(), packet.z());
        addedStack.useOn(clicked);
        changeHand(packet.hand(), hand -> useOnBlock(hand, clicked));
    }

    // a block takes an item to consume only where that places one, as berries do, or is water
    private void useOnBlock(Slot hand, PossibleBlock clicked) {
        addedStack.useOnBlock(hand, clicked);
        if (!hand.all(this::certainlyNotConsumed)) {
            use(hand);
        }
    }

    private boolean certainlyNotConsumed(ItemStack stack) {
        return stack.has(DataComponentType.CONSUMABLE)
                && data.placedBlocks(stack.type()).isEmpty()
                && !pours(stack);
    }

    // PotionItem.useOn and CauldronInteraction
    private static boolean pours(ItemStack stack) {
        PotionContents contents = stack.get(DataComponentType.POTION_CONTENTS);
        return contents != null && WATER.equals(contents.potion());
    }

    // MultiPlayerGameMode.interact: Player.interactOn. Entity.interactAt changes no hand on the client
    public void interact(Interact packet, TrackedEntity target) {
        boolean interacts = packet.action() == null || Interact.Action.INTERACT.equals(packet.action());
        if (!interacts || packet.hand() == null) {
            return;
        }
        if (target.type().equals(EntityType.ALLAY)) {
            changeHand(packet.hand(), Slot::takeOne);
            takeFromAllay();
        } else if (!target.type().equals(EntityType.PLAYER)) {
            changeHand(packet.hand(), hand -> useOnMob(hand, target.type()));
        }
    }

    private void useOnMob(Slot hand, EntityType mob) {
        addedStack.useOnMob(hand, mob);
        if (!hand.all(stack -> certainlyNotConsumed(stack, mob))) {
            hand.takeOne();
        }
    }

    // a mob takes no item to consume but its food, and none with durability but what it wears, Mob.interact
    private boolean certainlyNotConsumed(ItemStack stack, EntityType mob) {
        if (stack.has(DataComponentType.CONSUMABLE)) {
            return !mobFood.eats(mob, stack.type());
        }
        Equippable equippable = stack.get(DataComponentType.EQUIPPABLE);
        boolean mayBeWorn =
                equippable != null && (equippable.equipOnInteract() || EquipmentSlot.BODY.equals(equippable.slot()));
        return stack.has(DataComponentType.MAX_DAMAGE) && !mayBeWorn;
    }

    // Allay.mobInteract, whose item Player.addItem puts in the first free slot
    private void takeFromAllay() {
        for (int index = 0; index < InventoryIndex.HOTBAR_SIZE; index++) {
            Slot slot = menu.hotbar(index);
            if (!slot.isEmpty().isFalse()) {
                slot.predict();
            }
        }
    }

    // MultiPlayerGameMode.releaseUsingItem: Item.releaseUsing of the hand in use, which loads a crossbow and takes the
    // ammunition of a bow or a crossbow
    public void releaseUseItem() {
        changeHand(InteractionHand.MAIN_HAND, UseTracker::useInstantly);
        changeHand(InteractionHand.OFF_HAND, UseTracker::useInstantly);
    }

    // LivingEntity.completeUsingItem, on the use the client is in by then, which may be a later one than the
    // server's. ServerPlayer.handleExtraItemsCreatedOnUse gives the remainder of a larger stack
    public void completeUsingItem(UsingItem usingItem) {
        if (usingItem.mayUse(InteractionHand.OFF_HAND)) {
            consumeOne(menu.offHand());
        }
        if (usingItem.mayUse(InteractionHand.MAIN_HAND)) {
            for (int index = 0; index < selectedSlot.possibleCount(); index++) {
                consumeOne(menu.hotbar(selectedSlot.possible(index)));
            }
        }
    }

    private static void consumeOne(Slot hand) {
        int possible = hand.possibleCount();
        for (int index = 0; index < possible; index++) {
            ItemStack stack = hand.possible(index);
            if (!stack.has(DataComponentType.CONSUMABLE)) {
                continue;
            }
            if (stack.count() == 1) {
                UseRemainder remainder = stack.get(DataComponentType.USE_REMAINDER);
                hand.addPossible(remainder == null ? ItemStack.EMPTY : remainder.convertInto());
            } else {
                hand.takeOne();
            }
        }
    }

    // LivingEntity.startUsingItem takes nothing until LivingEntity.completeUsingItem
    private static void useInstantly(Slot hand) {
        if (!hand.all(UsableItems::usedOverTime)) {
            use(hand);
        }
    }

    // an item with durability never uses itself up on the client, ItemStack.hurtAndBreak needs a ServerLevel
    private static void use(Slot hand) {
        if (!hand.all(stack -> stack.has(DataComponentType.MAX_DAMAGE))) {
            hand.takeOne();
        }
    }

    private void changeHand(@Nullable InteractionHand hand, Consumer<Slot> change) {
        if (InteractionHand.OFF_HAND.equals(hand)) {
            change.accept(menu.offHand());
            return;
        }
        for (int index = 0; index < selectedSlot.possibleCount(); index++) {
            change.accept(menu.hotbar(selectedSlot.possible(index)));
        }
    }
}
