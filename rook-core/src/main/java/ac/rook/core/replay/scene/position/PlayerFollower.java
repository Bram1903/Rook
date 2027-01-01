/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.position;

import ac.rook.core.replay.scene.player.RecordedPlayer;
import ac.rook.core.replay.scene.update.PacketQueue;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.entity.move.EntityPosition;

// a server sends no steps for the player to that player's own client
public final class PlayerFollower implements ScenePart {

    private final RecordedPlayer player;
    private final PacketQueue queue;
    private EntityPosition sent;

    public PlayerFollower(RecordedPlayer player, PacketQueue queue) {
        this.player = player;
        this.queue = queue;
        this.sent = player.position();
    }

    @Override
    public void update() {
        EntityPosition now = player.position();
        if (!now.equals(sent)) {
            queue.addAll(player.sync());
            sent = now;
        }
    }
}
