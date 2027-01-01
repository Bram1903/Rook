/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.enchantment;

import ac.rook.protocol.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public final class ItemEnchantments {
    private final Map<Enchantment, Integer> levels;
    private final boolean showInTooltip;

    private ItemEnchantments(Map<Enchantment, Integer> levels, boolean showInTooltip) {
        Map<Enchantment, Integer> copied = new LinkedHashMap<>();
        for (Map.Entry<Enchantment, Integer> entry : levels.entrySet()) {
            copied.put(Objects.requireNonNull(entry.getKey()), Objects.requireNonNull(entry.getValue()));
        }

        this.levels = Collections.unmodifiableMap(copied);
        this.showInTooltip = showInTooltip;
    }

    public static ItemEnchantments of(Map<Enchantment, Integer> levels) {
        return new ItemEnchantments(levels, true);
    }

    public Map<Enchantment, Integer> levels() {
        return levels;
    }

    public boolean showInTooltip() {
        return showInTooltip;
    }

    public ItemEnchantments withShowInTooltip(boolean showInTooltip) {
        return new ItemEnchantments(levels, showInTooltip);
    }

    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof ItemEnchantments that
                && that.levels.equals(levels)
                && that.showInTooltip == showInTooltip;
    }

    @Override
    public int hashCode() {
        return Objects.hash(levels, showInTooltip);
    }

    @Override
    public String toString() {
        return "ItemEnchantments[levels=" + levels + ", showInTooltip=" + showInTooltip + "]";
    }
}
