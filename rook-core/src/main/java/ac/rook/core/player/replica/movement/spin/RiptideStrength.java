/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.spin;

import ac.rook.core.math.Span;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.Registry;
import ac.rook.protocol.registry.definition.Definitions;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.enchantment.ItemEnchantments;
import ac.rook.protocol.world.item.enchantment.Enchantment;
import ac.rook.protocol.world.item.enchantment.EnchantmentDefinition;
import ac.rook.protocol.world.item.enchantment.effect.EnchantmentValueEffect;
import ac.rook.protocol.world.item.enchantment.effect.LevelBasedValue;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// EnchantmentHelper.getTridentSpinAttackStrength
public final class RiptideStrength {

    private static final double UNLIMITED = 6.0E7; // ServerGamePacketListenerImpl.clampHorizontal, from end to end
    private static final int MAX_ORDERED = 4;
    private static final EnchantmentDefinition NO_STRENGTH = new EnchantmentDefinition(null);
    private static final EnchantmentDefinition RIPTIDE = new EnchantmentDefinition(
            new EnchantmentValueEffect.AddValue(new LevelBasedValue.Linear(1.5F, 0.75F))); // Enchantments.bootstrap

    private final ProtocolUser user;

    public RiptideStrength(ProtocolUser user) {
        this.user = user;
    }

    public void include(SlotContents hand, Span strengths) {
        for (int index = 0; index < hand.possibleCount(); index++) {
            ItemStack stack = hand.possible(index);
            if (stack.type().equals(ItemType.TRIDENT) && !hand.nextDamageWillBreak(index)) {
                include(stack, strengths);
            }
        }
    }

    private void include(ItemStack trident, Span strengths) {
        ItemEnchantments enchantments = trident.get(DataComponentType.ENCHANTMENTS);
        if (enchantments == null) {
            return;
        }
        List<LevelledEffect> effects = new ArrayList<>();
        boolean known = true;
        for (Map.Entry<Enchantment, Integer> entry : enchantments.levels().entrySet()) {
            EnchantmentDefinition definition = definition(entry.getKey());
            if (definition == null) {
                known = false;
            } else if (definition.tridentSpinAttackStrength() != null) {
                effects.add(new LevelledEffect(definition.tridentSpinAttackStrength(), entry.getValue()));
            }
        }
        if (!known || effects.size() > MAX_ORDERED) {
            strengths.include(0.0).include(UNLIMITED);
            return;
        }
        Span strength = new Span().clear();
        includeOrders(effects, new Span(0.0), strength);
        if (Double.isNaN(strength.max())) {
            strengths.include(0.0).include(UNLIMITED);
        } else if (strength.max() > 0.0) {
            strengths.include(Math.clamp(strength.min(), 0.0, UNLIMITED)).include(Math.min(strength.max(), UNLIMITED));
        }
    }

    // a server leaves out an entry of a pack the client has too, and of vanilla's only riptide launches
    private @Nullable EnchantmentDefinition definition(Enchantment enchantment) {
        Registry<Enchantment> registry = user.data().registry(Registries.ENCHANTMENT);
        if (registry.data(enchantment) == null) {
            return Enchantment.RIPTIDE.equals(enchantment) ? RIPTIDE : NO_STRENGTH;
        }
        return registry.definition(enchantment, Definitions.ENCHANTMENT);
    }

    // ItemEnchantments.entrySet goes by the hash of each Holder.Reference, which only that client has
    private static void includeOrders(List<LevelledEffect> left, Span strength, Span strengths) {
        if (left.isEmpty()) {
            strengths.include(strength);
            return;
        }
        for (int index = 0; index < left.size(); index++) {
            LevelledEffect next = left.remove(index);
            Span processed = new Span().set(strength);
            process(next.effect(), next.level(), processed);
            includeOrders(left, processed, strengths);
            left.add(index, next);
        }
    }

    private static void process(EnchantmentValueEffect effect, int level, Span strength) {
        switch (effect) {
            case EnchantmentValueEffect.AddValue(LevelBasedValue value) -> {
                float added = value.calculate(level);
                strength.set((float) strength.min() + added, (float) strength.max() + added);
            }
            case EnchantmentValueEffect.MultiplyValue(LevelBasedValue value) -> {
                float factor = value.calculate(level);
                strength.set((float) strength.min() * factor, (float) strength.max() * factor);
            }
            case EnchantmentValueEffect.SetValue(LevelBasedValue value) -> strength.set(value.calculate(level));
            case EnchantmentValueEffect.ScaleExponentially(LevelBasedValue base, LevelBasedValue exponent) -> {
                double factor = Math.pow(base.calculate(level), exponent.calculate(level));
                strength.set((float) (strength.min() * factor), (float) (strength.max() * factor));
            }
            case EnchantmentValueEffect.RemoveBinomial _ -> {
                if (strength.max() > 0.0) {
                    strength.include(-1.0); // it removes 1 for each part of the strength begun, or none
                }
            }
            case EnchantmentValueEffect.AllOf(List<EnchantmentValueEffect> effects) -> {
                for (EnchantmentValueEffect each : effects) {
                    process(each, level, strength);
                }
            }
        }
    }

    private record LevelledEffect(EnchantmentValueEffect effect, int level) {}
}
