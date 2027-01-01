/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.reach;

import ac.rook.core.player.action.attack.hit.EntityReach;
import ac.rook.core.player.replica.inventory.Inventory;
import ac.rook.core.player.replica.inventory.selection.SelectedSlot;
import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.status.attributes.Attributes;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.combat.AttackRange;

public final class ItemReach {

    private final Attributes attributes;
    private final Inventory inventory;
    private final PickMotion motion;

    private double max;
    private double itemMax;
    private double min;
    private double margin;
    private double picked;
    private boolean pickMayUseItem;
    private boolean marginCertain;
    private boolean attackMayIgnoreItem;

    public ItemReach(Attributes attributes, Inventory inventory, PickMotion motion) {
        this.attributes = attributes;
        this.inventory = inventory;
        this.motion = motion;
    }

    public void applyTo(EntityReach reach) {
        SplitState<Double> range = attributes.value(Attribute.ENTITY_INTERACTION_RANGE);
        clear();
        includeHotbar();
        if (attackMayIgnoreItem) {
            min = 0.0;
        }
        // Minecraft.startAttack calls AttackRange.isInRange again only for an item with a range
        boolean lengthened = attackMayIgnoreItem && pickMayUseItem;
        double motionMax = lengthened ? motion.max() : 0.0;
        boolean motionUnknown = motionMax == PickMotion.UNKNOWN;
        reach.rangeAtRest(Math.max(max, itemMax)).picked(lengthened ? picked : 0.0);
        if (lengthened && !motionUnknown) {
            itemMax = Math.max(itemMax, picked + margin + motionMax);
        }
        reach.range(Math.max(max, itemMax)).margin(margin).min(min);
        reach.serverRange(Math.max(range.newest(), itemMax)).rangePing(range.pendingPing());
        reach.pickMayUseItem(pickMayUseItem).marginCertain(marginCertain).motionUnknown(motionUnknown);
    }

    private void clear() {
        max = attributes.max(Attribute.ENTITY_INTERACTION_RANGE);
        itemMax = 0.0;
        min = Double.POSITIVE_INFINITY;
        margin = 0.0;
        picked = 0.0;
        pickMayUseItem = false;
        marginCertain = true;
        attackMayIgnoreItem = false;
    }

    private void includeHotbar() {
        SelectedSlot selected = inventory.selectedSlot();
        for (int slot = 0; slot < InventoryIndex.HOTBAR_SIZE; slot++) {
            boolean atPick = selected.mayPickWith(slot);
            boolean atAttack = selected.maySelect(slot);
            if (atPick || atAttack) {
                include(inventory.menu().hotbar(slot), atPick, atAttack);
            }
        }
    }

    private void include(SlotContents slot, boolean atPick, boolean atAttack) {
        attackMayIgnoreItem |=
                atAttack && !slot.has(DataComponentType.ATTACK_RANGE).isTrue();
        for (int index = 0; index < slot.possibleCount(); index++) {
            AttackRange range = slot.attackRange(index);
            if (range == null) {
                continue;
            }
            itemMax = Math.max(itemMax, rangeWithMargin(range));
            if (atAttack) {
                min = Math.min(min, Math.min(range.minReach(), range.minCreativeReach()) - range.hitboxMargin());
            }
            if (atPick) {
                marginCertain &= atAttack && (!pickMayUseItem || margin == range.hitboxMargin());
                pickMayUseItem = true;
                picked = Math.max(picked, range.maxReach());
                margin = Math.max(margin, range.hitboxMargin());
            }
        }
    }

    private static double rangeWithMargin(AttackRange range) {
        return range.maxReach() + range.hitboxMargin();
    }
}
