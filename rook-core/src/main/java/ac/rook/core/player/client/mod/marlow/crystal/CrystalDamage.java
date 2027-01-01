/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.marlow.crystal;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.status.effects.Effects;
import ac.rook.core.state.TriState;
import ac.rook.protocol.world.effect.MobEffect;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.equipment.EquipmentSlotGroup;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.equipment.ItemAttributeModifiers;

// AttackDamage.breaksCrystal of Marlow's Crystal Optimizer
final class CrystalDamage {

    private static final double PLAYER_DAMAGE = 1.0; // Player.createAttributes, and the server syncs no other
    private static final double STRENGTH_PER_LEVEL = 3.0; // MobEffects.STRENGTH
    private static final double WEAKNESS_PER_LEVEL = 4.0; // MobEffects.WEAKNESS

    private final RookPlayer player;

    CrystalDamage(RookPlayer player) {
        this.player = player;
    }

    // it leaves out a strength about to end, whose duration is not followed, so the least counts none
    TriState breaksCrystal() {
        SlotContents item = player.inventory().selected();
        double max = PLAYER_DAMAGE + maxDamage(item) + STRENGTH_PER_LEVEL * maxLevels(MobEffect.STRENGTH);
        double min = PLAYER_DAMAGE + minDamage(item);
        if (min - WEAKNESS_PER_LEVEL * maxLevels(MobEffect.WEAKNESS) > 0.0) {
            return TriState.TRUE;
        }
        return max - WEAKNESS_PER_LEVEL * minLevels(MobEffect.WEAKNESS) > 0.0 ? TriState.UNKNOWN : TriState.FALSE;
    }

    private int maxLevels(MobEffect effect) {
        return levels(player.effects().max(effect));
    }

    private int minLevels(MobEffect effect) {
        return levels(player.effects().min(effect));
    }

    private static int levels(int amplifier) {
        return amplifier == Effects.ABSENT ? 0 : amplifier + 1;
    }

    private static double maxDamage(SlotContents item) {
        double max = item.predicted() ? 0.0 : Double.NEGATIVE_INFINITY;
        for (int index = 0; index < item.possibleCount(); index++) {
            max = Math.max(max, damage(item.possible(index)));
        }
        return max;
    }

    private static double minDamage(SlotContents item) {
        double min = item.predicted() ? 0.0 : Double.POSITIVE_INFINITY;
        for (int index = 0; index < item.possibleCount(); index++) {
            min = Math.min(min, damage(item.possible(index)));
        }
        return min;
    }

    // ItemStack.forEachModifier for the main hand
    private static double damage(ItemStack item) {
        ItemAttributeModifiers modifiers = item.get(DataComponentType.ATTRIBUTE_MODIFIERS);
        double damage = 0.0;
        if (modifiers == null) {
            return damage;
        }
        for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
            if (Attribute.ATTACK_DAMAGE.equals(entry.attribute()) && inMainHand(entry.slot())) {
                damage += entry.modifier().amount();
            }
        }
        return damage;
    }

    private static boolean inMainHand(EquipmentSlotGroup slot) {
        return EquipmentSlotGroup.MAINHAND.equals(slot)
                || EquipmentSlotGroup.HAND.equals(slot)
                || EquipmentSlotGroup.ANY.equals(slot);
    }
}
