/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.trim;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.trim.material.TrimMaterialDefinition;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public final class TrimMaterialDefinitionCodec implements Codec<TrimMaterialDefinition> {

    private final @Nullable Codec<Identifier> palette;
    private final @Nullable Codec<String> assetName;
    private final @Nullable Codec<ItemType> ingredient;
    private final @Nullable Codec<Map<Identifier, String>> assets;
    private final Codec<Text> description;

    public TrimMaterialDefinitionCodec(
            @Nullable Codec<Identifier> palette,
            @Nullable Codec<String> assetName,
            @Nullable Codec<ItemType> ingredient,
            @Nullable Codec<Map<Identifier, String>> assets,
            Codec<Text> description) {
        this.palette = palette;
        this.assetName = assetName;
        this.ingredient = ingredient;
        this.assets = assets;
        this.description = description;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = palette == null ? index : palette.skip(buffer, index, end);
        at = at < 0 || assetName == null ? at : assetName.skip(buffer, at, end);
        at = at < 0 || ingredient == null ? at : ingredient.skip(buffer, at, end);
        at = at < 0 || assets == null ? at : assets.skip(buffer, at, end);
        return at < 0 ? -1 : description.skip(buffer, at, end);
    }

    @Override
    public TrimMaterialDefinition decode(Buffer buffer, int index) {
        int end = buffer.length();
        int at = index;
        Identifier paletteId = null;
        if (palette != null) {
            paletteId = palette.decode(buffer, at);
            at = palette.skip(buffer, at, end);
        }
        String name = null;
        if (assetName != null) {
            name = assetName.decode(buffer, at);
            at = assetName.skip(buffer, at, end);
        }
        ItemType item = null;
        if (ingredient != null) {
            item = ingredient.decode(buffer, at);
            at = ingredient.skip(buffer, at, end);
        }
        Map<Identifier, String> byAsset = Map.of();
        if (assets != null) {
            byAsset = assets.decode(buffer, at);
            at = assets.skip(buffer, at, end);
        }
        return new TrimMaterialDefinition(paletteId, name, item, byAsset, description.decode(buffer, at));
    }

    @Override
    public int encode(Buffer buffer, int index, TrimMaterialDefinition value) {
        int at = index;
        if (palette != null) {
            at = palette.encode(buffer, at, required(value.paletteId(), "palette"));
        }
        if (assetName != null) {
            at = assetName.encode(buffer, at, required(value.assetName(), "asset name"));
        }
        if (ingredient != null) {
            at = ingredient.encode(buffer, at, required(value.ingredient(), "ingredient"));
        }
        if (assets != null) {
            at = assets.encode(buffer, at, value.overrideArmorAssets());
        }
        return description.encode(buffer, at, value.description());
    }

    private static <T> T required(@Nullable T part, String name) {
        if (part == null) {
            throw new IllegalArgumentException("No " + name + " set on a trim material for this release");
        }
        return part;
    }
}
