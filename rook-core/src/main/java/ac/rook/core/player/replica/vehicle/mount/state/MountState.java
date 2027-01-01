/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount.state;

import ac.rook.core.state.TriState;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.item.ItemType;
import org.jspecify.annotations.Nullable;

public interface MountState {

    void update(EntityData data);

    default void ridingJump(long tick) {}

    default boolean steeredBySaddle() {
        return true;
    }

    default @Nullable ItemType steeredWith() {
        return null;
    }

    default TriState onStillTimeout() {
        return TriState.FALSE;
    }

    default boolean stationaryOnServer() {
        return false;
    }
}
