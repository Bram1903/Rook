/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal.equine;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.variant.LlamaVariant;

public final class Llama {
    public static final EntityDataField<LlamaVariant> VARIANT =
            EntityDataField.of("Llama.DATA_VARIANT_ID", LlamaVariant.class);

    private Llama() {}
}
