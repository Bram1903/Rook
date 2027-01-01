/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.result.offset;

import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

class KnockbackReductionTest {

    private static final int GROUND = 64;
    private static final double START = 8.5;
    private static final double AIR_DRAG = 0.91F; // LivingEntity.travelInAir
    private static final double GROUND_DRAG = 0.6F * 0.91F;
    private static final Vector3d KNOCKBACK = Vector3d.of(0.35, 0.4, -0.2);

    private final WorldSession world = new WorldSession(Release.V1_21_8);
    private Vector3d position = Vector3d.of(START, GROUND, START);
    private Vector3d motion = KNOCKBACK;

    @ParameterizedTest
    @CsvSource({
        "0.0, 0.0, 0.0", "0.8, 0.8, 0.8", "0.95, 0.95, 0.95", "0.99, 0.99, 0.99", // on every axis
        "0.95, 1.0, 0.95", "0.99, 1.0, 0.99", "1.0, 0.95, 1.0", "1.0, 0.99, 1.0", // sideways or up
        "0.95, 1.0, 1.0", "1.0, 1.0, 0.95", "0.6, 1.0, 0.6"
    })
    void reductionIsVelocity(double x, double y, double z) {
        assertThat(type(takeKnockback(x, y, z))).isEqualTo(OffsetType.VELOCITY);
    }

    @RepeatedTest(50)
    void randomReductionIsVelocity() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        assertThat(type(takeKnockback(random.nextDouble(0.99), random.nextDouble(1.0), random.nextDouble(1.0))))
                .isEqualTo(OffsetType.VELOCITY);
    }

    @Test
    void fullKnockbackFits() {
        assertThat(takeKnockback(1.0, 1.0, 1.0).possible()).isTrue();
    }

    @Test
    void fullKnockbackAndTooFarIsSpeed() {
        assertThat(type(takeKnockback(1.3, 1.0, 1.3))).isEqualTo(OffsetType.SPEED);
    }

    @Test
    void reductionOnOneAxisAndTooFarOnAnotherIsVelocity() {
        assertThat(type(takeKnockback(0.9, 1.0, 1.1))).isEqualTo(OffsetType.VELOCITY);
    }

    @Test
    void noKnockbackAndTooFarElsewhereIsVelocity() {
        assertThat(type(takeKnockback(0.0, 1.0, 4.0))).isEqualTo(OffsetType.VELOCITY);
    }

    @ParameterizedTest
    @CsvSource({
        "1, 0.0", "1, 0.5", "1, 0.8", "1, 0.95", "1, 0.99", "2, 0.0", "2, 0.8", "2, 0.95", "4, 0.0", "4, 0.8", "4, 0.95"
    })
    void laterReductionIsVelocity(int ticks, double share) {
        assertThat(type(reduceAfter(ticks, share, 1.0))).isEqualTo(OffsetType.VELOCITY);
    }

    @ParameterizedTest
    @CsvSource({"1, 0.0", "1, 0.8", "1, 0.95", "2, 0.8"})
    void laterVerticalReductionIsVelocity(int ticks, double share) {
        assertThat(type(reduceAfter(ticks, 1.0, share))).isEqualTo(OffsetType.VELOCITY);
    }

    @Test
    void movingFurtherAlongItLaterIsSpeed() {
        assertThat(type(reduceAfter(2, 1.4, 1.0))).isEqualTo(OffsetType.SPEED);
    }

    @Test
    void itFlagsOnceForEachKnockback() {
        assertThat(type(reduceAfter(1, 0.5, 1.0))).isEqualTo(OffsetType.VELOCITY);
        for (int tick = 0; tick < 5; tick++) {
            assertThat(type(step(0.0, 1.0))).isNotEqualTo(OffsetType.VELOCITY);
        }
    }

    @Test
    void theNextKnockbackFlagsAgain() {
        assertThat(type(reduceAfter(1, 0.5, 1.0))).isEqualTo(OffsetType.VELOCITY);
        world.confirmed(this::sendKnockback);
        assertThat(type(move(0.9 * KNOCKBACK.x(), KNOCKBACK.y(), 0.9 * KNOCKBACK.z(), false)))
                .isEqualTo(OffsetType.VELOCITY);
    }

    private static OffsetType type(SimulationResult result) {
        assertThat(result.checked()).isTrue();
        assertThat(result.possible()).isFalse();
        return result.details().type();
    }

    private SimulationResult reduceAfter(int ticks, double sideways, double up) {
        assertThat(takeKnockback(1.0, 1.0, 1.0).possible()).isTrue();
        motion = Vector3d.of(KNOCKBACK.x() * GROUND_DRAG, fall(KNOCKBACK.y()), KNOCKBACK.z() * GROUND_DRAG);
        for (int tick = 1; tick < ticks; tick++) {
            assertThat(step(1.0, 1.0).possible()).isTrue();
        }
        return step(sideways, up);
    }

    private SimulationResult step(double sideways, double up) {
        SimulationResult result = move(motion.x() * sideways, motion.y() * up, motion.z() * sideways, false);
        motion = Vector3d.of(motion.x() * AIR_DRAG, fall(motion.y()), motion.z() * AIR_DRAG);
        return result;
    }

    private static double fall(double rise) {
        return (rise - 0.08) * 0.98F;
    }

    private SimulationResult takeKnockback(double x, double y, double z) {
        world.confirmed(() -> world.groundChunk(0, 0));
        world.session().send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        for (int tick = 0; tick < 3; tick++) {
            move(0.0, 0.0, 0.0, true);
        }
        world.confirmed(this::sendKnockback);
        return move(KNOCKBACK.x() * x, KNOCKBACK.y() * y, KNOCKBACK.z() * z, false);
    }

    private void sendKnockback() {
        world.session().sendToClient(Play.Clientbound.SET_ENTITY_MOTION, packet -> {
            packet.entityId(world.player().user().entityId());
            packet.motion(KNOCKBACK);
        });
    }

    private SimulationResult move(double x, double y, double z, boolean onGround) {
        position = Vector3d.of(position.x() + x, position.y() + y, position.z() + z);
        world.session().send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
            move.position(position);
            move.onGround(onGround);
            move.horizontalCollision(false);
        });
        world.session().tickEnd();
        return world.player().simulation().result();
    }
}
