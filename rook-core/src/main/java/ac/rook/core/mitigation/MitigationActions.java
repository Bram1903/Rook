/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.protocol.user.ProtocolUser;
import org.jspecify.annotations.Nullable;

import java.util.List;

// what a mitigation has the server do to the player
public interface MitigationActions {

    static MitigationActions none() {
        return new MitigationActions() {};
    }

    default void stop(ProtocolUser user, MitigationType type) {}

    default void resyncInventory(ProtocolUser user) {}

    default void clearKnownMovement(ProtocolUser user) {}

    // where the server has the player, as ServerPlayer.setCamera does
    default void returnCamera(ProtocolUser user) {}

    // one place each tick. Setback.endPath is called where the server stops before the last
    default void setback(RookPlayer player, List<SetbackPosition> positions) {}

    // to the place, or where the server has it when there is none
    default void setBackVehicle(RookPlayer player, int vehicle, @Nullable SetbackPosition position) {}
}
