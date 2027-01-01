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
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.trim.pattern.TrimPatternDefinition;
import org.jspecify.annotations.Nullable;

public final class TrimPatternDefinitionCodec implements Codec<TrimPatternDefinition> {
    private static final NumberCodec FLAG = new BooleanCodec();

    private final Codec<Identifier> assetId;
    private final @Nullable Codec<ItemType> templateItem;
    private final Codec<Text> description;

    // through 1.21.4 the template item follows the asset
    public TrimPatternDefinitionCodec(
            Codec<Identifier> assetId, @Nullable Codec<ItemType> templateItem, Codec<Text> description) {
        this.assetId = assetId;
        this.templateItem = templateItem;
        this.description = description;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = assetId.skip(buffer, index, end);
        at = at < 0 || templateItem == null ? at : templateItem.skip(buffer, at, end);
        at = at < 0 ? -1 : description.skip(buffer, at, end);
        return at < 0 ? -1 : FLAG.skip(buffer, at, end);
    }

    @Override
    public TrimPatternDefinition decode(Buffer buffer, int index) {
        int end = buffer.length();
        int at = assetId.skip(buffer, index, end);
        ItemType template = null;
        if (templateItem != null) {
            template = templateItem.decode(buffer, at);
            at = templateItem.skip(buffer, at, end);
        }
        Text name = description.decode(buffer, at);
        at = description.skip(buffer, at, end);
        return new TrimPatternDefinition(assetId.decode(buffer, index), template, name, FLAG.decode(buffer, at) != 0);
    }

    @Override
    public int encode(Buffer buffer, int index, TrimPatternDefinition value) {
        int at = assetId.encode(buffer, index, value.assetId());
        if (templateItem != null) {
            ItemType template = value.templateItem();
            if (template == null) {
                throw new IllegalArgumentException("No template item set on a trim pattern for this release");
            }
            at = templateItem.encode(buffer, at, template);
        }
        at = description.encode(buffer, at, value.description());
        return FLAG.encode(buffer, at, value.decal() ? 1 : 0);
    }
}
