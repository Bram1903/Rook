/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.variant.painting;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

public record PaintingVariantDefinition(
        int width,
        int height,
        Identifier assetId,
        @Nullable Text title,
        @Nullable Text author) {}
