/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.living;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.player.PlayerModelPart;
import ac.rook.protocol.world.entity.player.hand.HumanoidArm;

import java.util.Set;

public final class Avatar {
    public static final EntityDataField<HumanoidArm> MAIN_HAND =
            EntityDataField.of("Avatar.DATA_PLAYER_MAIN_HAND", HumanoidArm.class);
    public static final EntityDataField<Set<PlayerModelPart>> MODE_CUSTOMISATION =
            EntityDataField.of("Avatar.DATA_PLAYER_MODE_CUSTOMISATION", Set.class);

    private Avatar() {}
}
