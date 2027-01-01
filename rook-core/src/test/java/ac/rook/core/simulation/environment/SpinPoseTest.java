/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment;

import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.living.LivingEntity;
import ac.rook.protocol.world.entity.data.field.living.LivingEntityFlag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SpinPoseTest {

    private static final double GROUND = 64.0;
    private static final double AT_BLOCK = 1.0 - (double) 0.3F; // half of Player.STANDING_DIMENSIONS

    private final WorldSession world = new WorldSession(Release.V1_21_11);

    @BeforeEach
    void standBeforeABlockAtTheHead() {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> world.block(0, 65, 1, BlockType.STONE));
        for (int tick = 0; tick < 5; tick++) {
            world.standAt(0.5, GROUND, AT_BLOCK);
        }
    }

    // Player.updatePlayerPose ends the pose of the spin only behind the move of the tick
    @Test
    void movesUnderTheBlockInTheTickTheSpinEnds() {
        world.confirmed(() -> spin(Set.of(LivingEntityFlag.SPIN_ATTACK)));
        world.standAt(0.5, GROUND, AT_BLOCK);
        world.confirmed(() -> spin(Set.of()));
        moveUnder();

        assertThat(enteredBlock()).isFalse();
    }

    @Test
    void movesUnderNoBlockOnceItStandsAgain() {
        world.confirmed(() -> spin(Set.of(LivingEntityFlag.SPIN_ATTACK)));
        world.standAt(0.5, GROUND, AT_BLOCK);
        world.confirmed(() -> spin(Set.of()));
        world.standAt(0.5, GROUND, AT_BLOCK);
        world.standAt(0.5, GROUND, AT_BLOCK);
        moveUnder();

        assertThat(enteredBlock()).isTrue();
    }

    private void spin(Set<LivingEntityFlag> flags) {
        world.session().sendToClient(Play.Clientbound.SET_ENTITY_DATA, data -> {
            data.entityId(world.player().user().entityId());
            data.entityData(EntityType.PLAYER).set(LivingEntity.LIVING_ENTITY_FLAGS, flags);
        });
    }

    private void moveUnder() {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(0.5, GROUND, AT_BLOCK + 0.09));
            move.onGround(true);
        });
        world.session().tickEnd();
    }

    private boolean enteredBlock() {
        return world.player().simulation().result().tick().enteredBlock();
    }
}
