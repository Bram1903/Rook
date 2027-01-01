/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.player.list;

import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public interface PlayerSink {

    // null for what the packet does not say of its players
    void player(UUID profileId, @Nullable String name, @Nullable GameMode gameMode);
}
