/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.monster;

import ac.rook.protocol.world.entity.data.EntityDataField;

public final class SpellcasterIllager {
    public static final EntityDataField<Byte> SPELL_CASTING =
            EntityDataField.of("SpellcasterIllager.DATA_SPELL_CASTING_ID", Byte.class);

    private SpellcasterIllager() {}
}
