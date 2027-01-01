/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.variant.painting;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.definition.DefinitionContext;
import ac.rook.protocol.registry.definition.DefinitionParts;
import ac.rook.protocol.registry.definition.read.DefinitionReader;
import org.jspecify.annotations.Nullable;

// the title and the author are optional, and one that is there but cannot be read fails the painting
public final class PaintingVariantReader implements DefinitionReader<PaintingVariantDefinition> {
    private static final String TITLE = "title";
    private static final String AUTHOR = "author";

    private final DefinitionParts parts;

    public PaintingVariantReader(DefinitionParts parts) {
        this.parts = parts;
    }

    @Override
    public @Nullable PaintingVariantDefinition read(Tag data, DefinitionContext context) {
        if (!(data instanceof CompoundTag compound)) {
            return null;
        }
        Integer width = parts.integer(compound, "width");
        Integer height = parts.integer(compound, "height");
        Identifier assetId = parts.identifier(compound, "asset_id");
        Text title = parts.text(compound, TITLE);
        Text author = parts.text(compound, AUTHOR);
        if (width == null
                || height == null
                || assetId == null
                || (title == null && compound.contains(TITLE))
                || (author == null && compound.contains(AUTHOR))) {
            return null;
        }
        return new PaintingVariantDefinition(width, height, assetId, title, author);
    }
}
