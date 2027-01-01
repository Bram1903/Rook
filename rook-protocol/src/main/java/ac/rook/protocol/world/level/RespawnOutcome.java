/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level;

import ac.rook.protocol.packet.play.clientbound.player.login.Respawn;
import ac.rook.protocol.packet.play.clientbound.player.login.Respawn.DataToKeep;
import ac.rook.protocol.world.dimension.Dimension;
import org.jspecify.annotations.Nullable;

public record RespawnOutcome(boolean replacesLevel, boolean keepsEntityData) {

    public static RespawnOutcome of(Respawn respawn, @Nullable Dimension current) {
        Dimension next = respawn.commonPlayerSpawnInfo().dimension();
        return new RespawnOutcome(
                current == null || !current.equals(next), respawn.dataToKeep().contains(DataToKeep.KEEP_ENTITY_DATA));
    }
}
