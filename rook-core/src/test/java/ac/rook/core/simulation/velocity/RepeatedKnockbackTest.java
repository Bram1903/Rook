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
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;
import ac.rook.protocol.world.sound.SoundEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// each knockback is applied once, also where two are the same
class RepeatedKnockbackTest {

    private static final int GROUND = 64;
    private static final double START = 8.5;
    private static final double GROUND_DRAG = 0.6F * 0.91F; // LivingEntity.travelInAir, of the tick it left the ground
    private static final Vector3d KNOCKBACK = Vector3d.of(0.35, 0.4, 0.0);
    private static final double FALL = (0.4 - 0.08) * 0.98F;

    private final WorldSession world = new WorldSession(Release.V1_21_8);
    private double x = START;
    private double y = GROUND;

    @BeforeEach
    void stand() {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        for (int tick = 0; tick < 3; tick++) {
            move(0.0, 0.0, true);
        }
    }

    @Test
    void bothOfTwoEqualExplosionsFit() {
        world.confirmed(this::explodeTwice);
        assertThat(move(0.7, 0.8 - 0.0784, false).possible()).isTrue();
    }

    @Test
    void oneOfTwoEqualExplosionsIsIgnored() {
        world.confirmed(this::explodeTwice);
        assertThat(move(0.35, 0.4 - 0.0784, false).details().type().displayName())
                .isEqualTo("Velocity");
    }

    @Test
    void theSecondOfTwoEqualMotionsStartsOver() {
        world.confirmed(this::motion);
        assertThat(move(0.35, 0.4, false).possible()).isTrue();
        world.confirmed(this::motion);
        assertThat(move(0.35, 0.4, false).possible()).isTrue();
    }

    @Test
    void theSecondOfTwoEqualMotionsIsIgnored() {
        world.confirmed(this::motion);
        assertThat(move(0.35, 0.4, false).possible()).isTrue();
        world.confirmed(this::motion);
        assertThat(move(0.35 * GROUND_DRAG, FALL, false).details().type().displayName())
                .isEqualTo("Velocity");
    }

    @Test
    void aMotionWithoutItsSecondPongIsAppliedOnce() {
        firstPongOnly(this::motion);
        assertThat(move(0.35, 0.4, false).possible()).isTrue();
        assertThat(move(0.35, 0.4, false).possible()).isFalse();
    }

    @Test
    void aMotionWithoutItsSecondPongSlowsDownAfter() {
        firstPongOnly(this::motion);
        assertThat(move(0.35, 0.4, false).possible()).isTrue();
        assertThat(move(0.35 * GROUND_DRAG, FALL, false).possible()).isTrue();
    }

    @Test
    void anExplosionWithoutItsSecondPongIsAppliedOnce() {
        firstPongOnly(this::explode);
        assertThat(move(0.35, 0.4 - 0.0784, false).possible()).isTrue();
        assertThat(move(0.35 * GROUND_DRAG + 0.35, (0.4 - 0.0784 - 0.08) * 0.98F + 0.4, false)
                        .possible())
                .isFalse();
    }

    // sent together, so a client that has the first has the second too
    @Test
    void twoEqualMotionsWithoutTheirSecondPongAreNotAppliedApart() {
        firstPongOnly(() -> {
            motion();
            motion();
        });
        assertThat(move(0.35, 0.4, false).possible()).isTrue();
        assertThat(move(0.35, 0.4, false).possible()).isFalse();
    }

    private void firstPongOnly(Runnable sent) {
        world.session().pong(world.serverTick(sent)[0]);
    }

    private void motion() {
        world.session().sendToClient(Play.Clientbound.SET_ENTITY_MOTION, packet -> {
            packet.entityId(world.player().user().entityId());
            packet.motion(KNOCKBACK);
        });
    }

    private void explodeTwice() {
        explode();
        explode();
    }

    private void explode() {
        world.session().sendToClient(Play.Clientbound.EXPLODE, packet -> {
            packet.position(Vector3d.of(2.0, GROUND, 4.0));
            packet.playerKnockback(KNOCKBACK);
            packet.explosionParticle(Particle.of(ParticleType.EXPLOSION));
            packet.explosionSound(SoundEvent.ITEM_SHEARS_SNIP);
        });
    }

    private SimulationResult move(double byX, double byY, boolean onGround) {
        x += byX;
        y += byY;
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(Vector3d.of(x, y, START));
            move.onGround(onGround);
            move.horizontalCollision(false);
        });
        world.session().tickEnd();
        return world.player().simulation().result();
    }
}
