/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.shape;

import ac.rook.core.math.Area;
import ac.rook.core.world.WorldSession;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.MovedBox;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RiseQueryTest {

    private static final BlockType CARPET = new BlockType(Identifier.withDefaultNamespace("white_carpet"));
    private static final double JUMP = 0.42F;

    private final WorldSession session = new WorldSession(Release.V26_2);

    @Test
    void aJumpOverACarpetIntoABlockBehindItMayStayLevelAlsoUnderACeiling() {
        session.confirmed(() -> session.groundChunk(0, 0));
        session.confirmed(() -> session.block(9, 64, 8, CARPET));
        assertThat(mayStayLevel()).isFalse();

        session.confirmed(() -> session.block(9, 64, 9, BlockType.STONE));
        assertThat(mayStayLevel()).isTrue();

        session.confirmed(() -> {
            for (int x = 7; x < 11; x++) {
                for (int z = 7; z < 11; z++) {
                    session.block(x, 66, z, BlockType.STONE);
                }
            }
        });
        assertThat(mayStayLevel()).isTrue();

        session.confirmed(() -> session.block(9, 65, 8, BlockType.STONE));
        assertThat(mayStayLevel()).isFalse();
    }

    // against the carpet's side, and past the block on the ground
    private boolean mayStayLevel() {
        MovedBox box = new MovedBox();
        box.last().set(8.2, 64.0, 8.39, 8.8, 65.8, 8.99);
        box.smallestLast().set(box.last());
        box.now().set(8.4, 64.0, 8.7, 9.0, 65.8, 9.3);
        box.smallestNow().set(box.now());
        BlockCollision collision = new BlockCollision();
        ColliderQuery colliders = new ColliderQuery(session.world());
        colliders.findSides(box, collision);
        new RiseQuery(colliders, _ -> false).collect(box, 0.2, 0.31, JUMP, collision);
        Area jump = new Area().set(0.32, JUMP, 0.31);
        return collision.riseStopOverX().mayBeShorter(jump, Math.hypot(0.2, 0.31));
    }
}
