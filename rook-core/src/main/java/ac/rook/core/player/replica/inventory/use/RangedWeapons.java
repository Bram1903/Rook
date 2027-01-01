/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.use;

import ac.rook.core.math.Span;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.InventoryMenu;
import ac.rook.core.player.replica.inventory.slot.Slot;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.movement.spin.RiptideStrength;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.tag.TagKey;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.item.ItemType;

import java.util.Set;

// BowItem.use and TridentItem.use. A crossbow is left out, since the client loads it ahead of the server's packet
final class RangedWeapons {

    private static final TagKey<ItemType> ARROWS = new TagKey<>(Identifier.withDefaultNamespace("arrows"));

    private final InventoryMenu menu;
    private final ProtocolUser user;
    private final RiptideStrength riptideStrength;

    RangedWeapons(RookPlayer player) {
        this.menu = player.inventory().menu();
        this.user = player.user();
        this.riptideStrength = new RiptideStrength(user);
    }

    boolean certainlyDraws(SlotContents hand) {
        if (hand.all(stack -> stack.type().equals(ItemType.BOW))) {
            return hasArrow();
        }
        return hand.all(stack -> stack.type().equals(ItemType.TRIDENT)) && !mayBreak(hand) && !mayLaunch(hand);
    }

    private static boolean mayBreak(SlotContents trident) {
        for (int index = 0; index < trident.possibleCount(); index++) {
            if (trident.nextDamageWillBreak(index)) {
                return true;
            }
        }
        return false;
    }

    // Player.getProjectile
    private boolean hasArrow() {
        Set<ItemType> arrows = user.data().registry(Registries.ITEM).tag(ARROWS);
        for (int index = 0; index <= InventoryIndex.OFF_HAND; index++) {
            Slot slot = menu.inventorySlot(index);
            if (slot != null && certainlyHolds(slot, arrows)) {
                return true;
            }
        }
        return false;
    }

    private static boolean certainlyHolds(SlotContents slot, Set<ItemType> items) {
        return !slot.mayHoldOther() && slot.minCount() > 0 && slot.all((of, stack) -> of.contains(stack.type()), items);
    }

    private boolean mayLaunch(SlotContents trident) {
        Span strengths = new Span().clear();
        riptideStrength.include(trident, strengths);
        return !strengths.isEmpty();
    }
}
