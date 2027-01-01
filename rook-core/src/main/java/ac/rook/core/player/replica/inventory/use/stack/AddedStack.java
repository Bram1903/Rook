/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use.stack;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;

import java.util.Set;
import java.util.function.Predicate;

// the stack Inventory.add puts in the first free slot, before the server sends it
final class AddedStack {

    private static final ItemType COMPASS = new ItemType(Identifier.withDefaultNamespace("compass"));
    private static final Set<BlockType> HIVES = Set.of(block("beehive"), block("bee_nest"));
    private static final BlockType LODESTONE = block("lodestone");

    // AbstractCow.mobInteract and Goat.mobInteract, SulfurCube.canBePickedUpWithBucket
    private static final Set<EntityType> FILL_BUCKET =
            Set.of(mob("cow"), mob("mooshroom"), mob("goat"), EntityType.SULFUR_CUBE);
    private static final EntityType FILLS_BOWL = mob("mooshroom"); // MushroomCow.mobInteract

    private final RookPlayer player;
    private final InventoryMenu menu;

    AddedStack(RookPlayer player) {
        this.player = player;
        this.menu = player.inventory().menu();
    }

    // BottleItem.use
    void useInAir(SlotContents hand) {
        if (hand.any(stack -> splits(stack, ItemType.GLASS_BOTTLE))) {
            add();
        }
    }

    // BucketItem.use, for what its look may have filled it with
    void fillBucket(SlotContents hand, ItemStack filled) {
        if (hand.any(stack -> splits(stack, ItemType.BUCKET))) {
            add();
        }
        mayBe(filled);
    }

    // BeehiveBlock.useItemOn and CompassItem.useOn
    void useOnBlock(SlotContents hand, PossibleBlock clicked) {
        boolean bottled = hand.any(stack -> splits(stack, ItemType.GLASS_BOTTLE)) && mayBe(clicked, HIVES::contains);
        if (bottled || hand.any(stack -> splits(stack, COMPASS)) && mayBe(clicked, LODESTONE::equals)) {
            add();
        }
    }

    void useOnMob(SlotContents hand, EntityType mob) {
        boolean bucket = FILL_BUCKET.contains(mob) && hand.any(stack -> splits(stack, ItemType.BUCKET));
        if (bucket || FILLS_BOWL.equals(mob) && hand.any(stack -> splits(stack, ItemType.BOWL))) {
            add();
        }
    }

    private static BlockType block(String name) {
        return new BlockType(Identifier.withDefaultNamespace(name));
    }

    private static EntityType mob(String name) {
        return new EntityType(Identifier.withDefaultNamespace(name));
    }

    private void mayBe(ItemStack stack) {
        for (int index = 0; index < InventoryIndex.ITEMS_SIZE; index++) {
            Slot slot = menu.inventorySlot(index);
            if (slot.mayHoldOther()) {
                slot.addPossible(stack);
            }
        }
    }

    // ItemUtils.createFilledResult, which leaves the rest of a larger stack in the hand, and in creative all of it
    private boolean splits(ItemStack stack, ItemType item) {
        return (stack.count() > 1 || player.mayBeCreative()) && stack.type().equals(item);
    }

    // FlowerPotBlock.useWithoutItem
    void useOn(PossibleBlock clicked) {
        if (mayBe(clicked, AddedStack::isPotted)) {
            add();
        }
    }

    private static boolean mayBe(PossibleBlock clicked, Predicate<BlockType> kind) {
        if (clicked instanceof PossibleBlock.Unknown(var oneOf)) {
            return oneOf == null || oneOf.stream().anyMatch(block -> kind.test(block.type()));
        }
        return clicked.matches(state -> kind.test(state.type())).canBeTrue();
    }

    private static boolean isPotted(BlockType block) {
        return block.identifier().path().startsWith("potted_");
    }

    // Inventory.getFreeSlot
    private void add() {
        TriState empty = TriState.FALSE;
        for (int index = 0; index < InventoryIndex.ITEMS_SIZE && !empty.isTrue(); index++) {
            Slot slot = menu.inventorySlot(index);
            empty = slot.isEmpty();
            if (empty.canBeTrue()) {
                slot.predict();
            }
        }
    }
}
