/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

import ac.rook.core.entity.EntityContact;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.protocol.release.Release;

public final class UnsentPush {

    private static final Release SENDS_AFTER_BLOCK_ENTITIES = Release.V26_3; // Minecraft.tick, sendChanges
    private static final double HALF_WIDTH = 0.3F; // Player.STANDING_DIMENSIONS
    private static final double STANDING_HEIGHT = 1.8F;

    private final Displacement pushed = new Displacement();
    private final MutableBox body = MutableBox.empty();

    public Displacement of(RookPlayer player, SentPosition sent) {
        pushed.clear();
        if (!sendsBeforeBlockEntities(player)) {
            return pushed;
        }
        double scale = player.attributes().appliedScale().max();
        double halfWidth = HALF_WIDTH * scale;
        body.set(
                sent.x() - halfWidth,
                sent.y(),
                sent.z() - halfWidth,
                sent.x() + halfWidth,
                sent.y() + STANDING_HEIGHT * scale,
                sent.z() + halfWidth);
        player.world().moving().pushOn(body, pushed);
        player.entities().shellsPushOn(body.inflate(EntityContact.SHELL_PEEK), pushed);
        return pushed;
    }

    public static boolean sendsBeforeBlockEntities(RookPlayer player) {
        return player.user().protocol().isBefore(SENDS_AFTER_BLOCK_ENTITIES);
    }
}
