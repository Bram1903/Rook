/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.trim.material;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.item.ItemType;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record TrimMaterialDefinition(
        @Nullable Identifier paletteId,
        @Nullable String assetName,
        @Nullable ItemType ingredient,
        Map<Identifier, String> overrideArmorAssets,
        Text description) {

    public TrimMaterialDefinition {
        overrideArmorAssets = Collections.unmodifiableMap(new LinkedHashMap<>(overrideArmorAssets));
    }
}
