/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.gui.replay.status;

import ac.rook.core.config.message.gui.record.ReplayStatusText;
import ac.rook.core.replay.world.player.inventory.RecordedItem;
import ac.rook.plugin.staff.gui.view.slot.Icon;
import ac.rook.plugin.text.PlainText;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.paper.PaperProtocol;
import ac.rook.protocol.registry.RegistryEntry;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.value.effect.MobEffectInstance;
import ac.rook.protocol.world.item.component.value.effect.PotionContents;
import ac.rook.protocol.world.item.component.value.enchantment.ItemEnchantments;
import ac.rook.protocol.world.item.component.value.text.ItemLore;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import net.kyori.adventure.text.Component;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Set;
import java.util.function.ObjIntConsumer;
import java.util.stream.Collectors;

// recorded items as this server has them, with the names of the components Bukkit does not show
final class RecordedItems {

    private static final Set<DataComponentType<?>> SHOWN = Set.of(
            DataComponentType.CUSTOM_NAME,
            DataComponentType.LORE,
            DataComponentType.DAMAGE,
            DataComponentType.ENCHANTMENTS,
            DataComponentType.STORED_ENCHANTMENTS,
            DataComponentType.POTION_CONTENTS);

    private final ReplayStatusText text;

    RecordedItems(ReplayStatusText text) {
        this.text = text;
    }

    Icon icon(RecordedItem recorded) {
        ItemStack item = recorded.stack();
        if (item.isEmpty()) {
            return recorded.whole() ? Icon.EMPTY : Icon.of(Material.BARRIER, text.unknownItem());
        }
        Material material = Registry.MATERIAL.get(key(item.type()));
        if (material == null || !material.isItem()) {
            return Icon.of(Material.BARRIER, text.unknownItem())
                    .line(Component.text(item.type().identifier().path()));
        }
        org.bukkit.inventory.ItemStack stack = org.bukkit.inventory.ItemStack.of(material, item.count());
        stack.editMeta(meta -> apply(item, meta));
        Icon icon = Icon.of(stack);
        if (!recorded.whole()) {
            icon = icon.line(text.unknownDetails());
        }
        String others = others(item);
        return others.isEmpty() ? icon : icon.line(text.notShown(), "details", others);
    }

    private static void apply(ItemStack item, ItemMeta meta) {
        Text name = item.get(DataComponentType.CUSTOM_NAME);
        if (name != null) {
            meta.customName(PaperProtocol.component(name));
        }
        ItemLore lore = item.get(DataComponentType.LORE);
        if (lore != null) {
            meta.lore(lore.lines().stream().map(PaperProtocol::component).toList());
        }
        levels(item, DataComponentType.ENCHANTMENTS, (type, level) -> meta.addEnchant(type, level, true));
        if (meta instanceof EnchantmentStorageMeta book) {
            levels(
                    item,
                    DataComponentType.STORED_ENCHANTMENTS,
                    (type, level) -> book.addStoredEnchant(type, level, true));
        }
        Integer damage = item.get(DataComponentType.DAMAGE);
        if (damage != null && damage > 0 && meta instanceof Damageable damaged) {
            damaged.setDamage(damage);
        }
        PotionContents potion = item.get(DataComponentType.POTION_CONTENTS);
        if (potion != null && meta instanceof PotionMeta bottle) {
            apply(potion, bottle);
        }
    }

    private static void apply(PotionContents potion, PotionMeta bottle) {
        if (potion.potion() != null) {
            bottle.setBasePotionType(Registry.POTION.get(key(potion.potion())));
        }
        for (MobEffectInstance effect : potion.customEffects()) {
            PotionEffectType type = registry(RegistryKey.MOB_EFFECT).get(key(effect.effect()));
            if (type != null) {
                bottle.addCustomEffect(new PotionEffect(type, effect.duration(), effect.amplifier()), true);
            }
        }
    }

    private static void levels(
            ItemStack item, DataComponentType<ItemEnchantments> component, ObjIntConsumer<Enchantment> each) {
        ItemEnchantments enchantments = item.get(component);
        if (enchantments == null) {
            return;
        }
        enchantments.levels().forEach((type, level) -> {
            Enchantment enchantment = registry(RegistryKey.ENCHANTMENT).get(key(type));
            if (enchantment != null) {
                each.accept(enchantment, level);
            }
        });
    }

    private static <T extends Keyed> Registry<T> registry(RegistryKey<T> key) {
        return RegistryAccess.registryAccess().getRegistry(key);
    }

    private static NamespacedKey key(RegistryEntry entry) {
        return new NamespacedKey(
                entry.identifier().namespace(), entry.identifier().path());
    }

    private static String others(ItemStack item) {
        return item.patch().added().stream()
                .filter(component -> !SHOWN.contains(component))
                .map(component -> PlainText.words(component.identifier().path()))
                .sorted()
                .collect(Collectors.joining(", "));
    }
}
