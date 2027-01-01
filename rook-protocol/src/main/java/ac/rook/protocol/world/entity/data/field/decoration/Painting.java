/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.decoration;

import ac.rook.protocol.registry.holder.Holder;
import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariant;
import ac.rook.protocol.world.entity.variant.painting.PaintingVariantDefinition;

public final class Painting {
    public static final EntityDataField<Holder<PaintingVariant, PaintingVariantDefinition>> VARIANT =
            EntityDataField.of("Painting.DATA_PAINTING_VARIANT_ID", Holder.class);

    private Painting() {}
}
