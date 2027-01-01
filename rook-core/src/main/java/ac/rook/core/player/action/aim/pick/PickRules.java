/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.pick;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;

public interface PickRules {

    IgnoredEntities attack(TrackedEntity target, long tick);

    IgnoredEntities use(UseItemOn packet, long tick);

    boolean mayIgnore(int entityId, long tick);

    boolean mayTargetBoth(int entityId, int otherId, long tick);
}
