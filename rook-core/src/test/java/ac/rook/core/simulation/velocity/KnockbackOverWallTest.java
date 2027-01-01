/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.velocity;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;
import ac.rook.protocol.world.sound.SoundEvent;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// Entity.collide stays on the ground where a knockback over a low wall gets less far
class KnockbackOverWallTest {

    private static final int WALL = 5;
    private static final int GROUND = 64;
    private static final double START_X = 3.6;
    private static final double START_Z = 4.4;
    private static final double AT_WALL = WALL - 0.3F;
    private static final Vector3d EXPLOSION = Vector3d.of(0.8, 0.6, 0.4);
    private static final Vector3d KNOCKBACK = Vector3d.of(1.2, 1.0, 0.7); // which an explosion ahead adds nothing to

    private final WorldSession world = new WorldSession(Release.V1_21_8);

    @Test
    void itStaysLevelWithABlockBesideTheWayOver() {
        assertThat(stayLevel(true).hasOffset()).isFalse();
    }

    @Test
    void itRisesWithNothingBesideIt() {
        assertThat(stayLevel(false).hasOffset()).isTrue();
    }

    private SimulationResult stayLevel(boolean beside) {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.confirmed(() -> {
            for (int z = 3; z < 7; z++) {
                world.block(WALL, GROUND, z, BlockType.STONE);
                world.block(WALL, GROUND + 3, z, BlockType.STONE); // over the head
            }
            if (beside) {
                world.block(WALL, GROUND + 1, 5, BlockType.STONE);
            }
        });
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        for (int tick = 0; tick < 3; tick++) {
            move(START_X, START_Z, true);
        }
        world.confirmed(() -> {
            world.session().sendToClient(Play.Clientbound.EXPLODE, explode -> {
                explode.position(Vector3d.of(2.0, GROUND, 4.0));
                explode.playerKnockback(EXPLOSION);
                explode.explosionParticle(Particle.of(ParticleType.EXPLOSION));
                explode.explosionSound(SoundEvent.ITEM_SHEARS_SNIP);
            });
            world.session().sendToClient(Play.Clientbound.SET_ENTITY_MOTION, packet -> {
                packet.entityId(world.player().user().entityId());
                packet.motion(KNOCKBACK);
            });
        });
        move(AT_WALL, START_Z + KNOCKBACK.z(), false);
        SimulationResult result = world.player().simulation().result();
        assertThat(result.checked()).isTrue();
        return result;
    }

    private void move(double x, double z, boolean onGround) {
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, GROUND, z));
            move.onGround(onGround);
            move.horizontalCollision(!onGround);
        });
        world.session().tickEnd();
    }
}
