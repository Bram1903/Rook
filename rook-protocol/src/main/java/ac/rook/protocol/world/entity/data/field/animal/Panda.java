/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.animal;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class Panda {
    public static final EntityDataField<Byte> MAIN_GENE = EntityDataField.of("Panda.MAIN_GENE_ID", Byte.class);
    public static final EntityDataField<Byte> HIDDEN_GENE = EntityDataField.of("Panda.HIDDEN_GENE_ID", Byte.class);
    public static final EntityDataField<Byte> FLAGS = EntityDataField.of("Panda.DATA_ID_FLAGS", Byte.class);

    private Panda() {}
}
