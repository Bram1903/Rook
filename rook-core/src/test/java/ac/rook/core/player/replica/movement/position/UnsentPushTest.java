/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

import ac.rook.core.world.WorldSession;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.offset;

class UnsentPushTest {

    private static final double GROUND = 64.0;
    private static final double ON_BOX = GROUND + 1.0;
    private static final double LID_PUSH = 0.11; // ShulkerBoxBlockEntity.moveCollidedEntities

    // ShulkerBoxBlockEntity.moveCollidedEntities takes everyone whose box touches the lid, 0.3 to each side
    @ParameterizedTest
    @ValueSource(doubles = {4.5, 3.8, 5.2})
    void anOpeningLidPushesWhoeverStandsPartlyOnIt(double x) {
        assertThat(pushed(Release.V1_21_11, x).y().max()).isCloseTo(LID_PUSH, offset(1.0E-6));
    }

    @ParameterizedTest
    @ValueSource(doubles = {3.6, 5.4})
    void anOpeningLidLeavesWhoeverStandsBesideIt(double x) {
        assertThat(pushed(Release.V1_21_11, x).isZero()).isTrue();
    }

    @Test
    void aPushAheadOfTheMoveIsSent() {
        assertThat(pushed(Release.V26_3, 3.8).isZero()).isTrue();
    }

    private static Displacement pushed(Release release, double x) {
        WorldSession world = new WorldSession(release);
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> world.block(4, (int) GROUND, 4, BlockType.SHULKER_BOX));
        world.standAt(x, ON_BOX, 4.5);
        world.confirmed(() -> world.session().sendToClient(Play.Clientbound.BLOCK_EVENT, event -> {
            event.position(new BlockPosition(4, (int) GROUND, 4));
            event.eventType(1);
            event.eventData(1);
            event.blockType(BlockType.SHULKER_BOX);
        }));
        return new UnsentPush().of(world.player(), world.player().positions().previous());
    }
}
