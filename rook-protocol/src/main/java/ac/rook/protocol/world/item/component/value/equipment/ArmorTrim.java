/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.equipment;

import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.world.item.trim.material.TrimMaterial;
import ac.rook.protocol.world.item.trim.material.TrimMaterialDefinition;
import ac.rook.protocol.world.item.trim.pattern.TrimPattern;
import ac.rook.protocol.world.item.trim.pattern.TrimPatternDefinition;

public record ArmorTrim(
        Holder<TrimMaterial, TrimMaterialDefinition> material,
        Holder<TrimPattern, TrimPatternDefinition> pattern,
        boolean showInTooltip) {
    public static ArmorTrim of(
            Holder<TrimMaterial, TrimMaterialDefinition> material, Holder<TrimPattern, TrimPatternDefinition> pattern) {
        return new ArmorTrim(material, pattern, true);
    }

    public ArmorTrim withShowInTooltip(boolean showInTooltip) {
        return new ArmorTrim(material, pattern, showInTooltip);
    }
}
