/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.tag.TagKey;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.consume.FoodProperties;
import ac.rook.protocol.world.item.component.value.equipment.Equippable;

// Item.use and the items that override it, where LocalPlayer.startUsingItem follows for certain
final class UseStart {

    private static final TagKey<ItemType> SWORDS = new TagKey<>(Identifier.withDefaultNamespace("swords"));

    private final RookPlayer player;
    private final RangedWeapons rangedWeapons;
    private final boolean blocksByComponent;

    UseStart(RookPlayer player) {
        this.player = player;
        this.rangedWeapons = new RangedWeapons(player);
        this.blocksByComponent = player.user().protocol().isAtLeast(Release.V1_21_5);
    }

    // a stack still on its way to the client may end the use
    boolean certain(SlotContents used) {
        return !used.mayHoldOther()
                && used.minCount() > 0
                && used.newestConfirmed()
                && used.all(this::certainlyReady)
                && (used.all(this::certainlyStarts) || rangedWeapons.certainlyDraws(used));
    }

    private boolean certainlyReady(ItemStack stack) {
        return player.inventory().cooldowns().isOnCooldown(stack).isFalse();
    }

    private boolean certainlyStarts(ItemStack stack) {
        if (stack.type().equals(ItemType.SPYGLASS)) {
            return true;
        }
        if (UsableItems.overridesUse(stack.type())) {
            return false;
        }
        return stack.has(DataComponentType.CONSUMABLE)
                ? UsableItems.consumedOverTime(stack) && canConsume(stack)
                : blocks(stack) && !swappable(stack);
    }

    // Consumable.canConsume
    private boolean canConsume(ItemStack stack) {
        FoodProperties eaten = stack.get(DataComponentType.FOOD);
        return eaten == null || eaten.canAlwaysEat() || player.food().certainlyNeedsFood();
    }

    // ShieldItem.use up to 1.21.4. Item.use from then on, which a sword has as well
    private boolean blocks(ItemStack stack) {
        boolean shield = stack.type().equals(ItemType.SHIELD);
        return blocksByComponent
                ? stack.has(DataComponentType.BLOCKS_ATTACKS) && (shield || isSword(stack.type()))
                : shield;
    }

    private boolean isSword(ItemType item) {
        return player.user().data().registry(Registries.ITEM).tag(SWORDS).contains(item);
    }

    private static boolean swappable(ItemStack stack) {
        Equippable equippable = stack.get(DataComponentType.EQUIPPABLE);
        return equippable != null && equippable.swappable();
    }
}
