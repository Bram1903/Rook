/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.level;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.BlockKind;
import ac.rook.protocol.world.entity.Attribute;

public final class PortalContact {

    private static final double HALF_WIDTH = 0.3; // EntityType.PLAYER, 0.6 wide
    private static final double HEIGHT = 1.8; // EntityType.PLAYER, 1.8 high
    private static final double TICK_PATH = 1.0; // Entity.checkInsideBlocks reads along the move, not where it ends

    private PortalContact() {}

    public static TriState mayTouch(RookPlayer player) {
        SentPosition at = player.positions().current();
        double scale = player.attributes().max(Attribute.SCALE);
        double halfWidth = HALF_WIDTH * scale;
        return player.world()
                .query()
                .box(
                        at.x() - halfWidth,
                        at.y(),
                        at.z() - halfWidth,
                        at.x() + halfWidth,
                        at.y() + HEIGHT * scale,
                        at.z() + halfWidth)
                .expand(TICK_PATH)
                .containsAny(BlockKind.NETHER_PORTAL)
                .result();
    }
}
