/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value;

import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.world.block.pattern.BannerPattern;
import ac.rook.protocol.world.block.pattern.BannerPatternDefinition;
import ac.rook.protocol.world.item.DyeColor;

import java.util.List;

public record BannerPatternLayers(List<Layer> layers) {
    public BannerPatternLayers {
        layers = List.copyOf(layers);
    }

    @Override
    public String toString() {
        return "BannerPatternLayers" + layers;
    }

    public record Layer(Holder<BannerPattern, BannerPatternDefinition> pattern, DyeColor color) {}
}
