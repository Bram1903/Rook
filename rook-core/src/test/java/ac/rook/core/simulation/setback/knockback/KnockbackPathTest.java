/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.knockback;

import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.simulation.Ticks;
import ac.rook.core.simulation.environment.collision.EntityColliders;
import ac.rook.core.simulation.environment.ground.StandingGround;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.setback.SetbackPath;
import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.WorldSession;
import ac.rook.core.world.collision.ServerSurroundings;
import ac.rook.core.world.collision.ground.StandingQuery;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

// where vanilla's own client ends that is hit without a key held, and where a setback takes one that did not move
class KnockbackPathTest {

    private static final double START_X = 1.5;
    private static final double START_Y = 64.0;
    private static final double Z = 8.5;
    private static final double PRECISION = 0.001;

    private enum Obstacle {
        NONE,
        STEP,
        WALL,
        EDGE
    }

    static List<Arguments> hits() {
        return List.of(
                Arguments.of(BlockType.STONE, Obstacle.NONE, 0.4, 0.36, 1.9886, 0.0),
                Arguments.of(BlockType.STONE, Obstacle.NONE, 0.7, 0.4, 3.6160, 0.0),
                Arguments.of(BlockType.STONE, Obstacle.NONE, 1.2, 0.4, 6.2027, 0.0),
                Arguments.of(BlockType.STONE, Obstacle.NONE, 1.7, 0.4, 8.7873, 0.0),
                Arguments.of(BlockType.STONE, Obstacle.NONE, 1.2, 0.9, 7.7424, 0.0),
                Arguments.of(BlockType.STONE, Obstacle.NONE, 2.0, 1.0, 13.1181, 0.0),
                Arguments.of(BlockType.STONE, Obstacle.NONE, 1.0, 1.5, 6.8839, 0.0),
                Arguments.of(BlockType.STONE, Obstacle.NONE, 3.5, 0.5, 19.7321, 0.0),
                Arguments.of(BlockType.ICE, Obstacle.NONE, 0.7, 0.4, 7.1560, 0.0),
                Arguments.of(BlockType.SLIME_BLOCK, Obstacle.NONE, 1.2, 0.9, 10.6239, 0.0),
                Arguments.of(BlockType.SOUL_SAND, Obstacle.NONE, 0.7, 0.4, 1.7074, 0.0),
                Arguments.of(BlockType.HONEY_BLOCK, Obstacle.NONE, 0.7, 0.4, 1.7074, 0.0),
                Arguments.of(BlockType.STONE, Obstacle.STEP, 0.7, 0.4, 3.4844, 0.5),
                Arguments.of(BlockType.STONE, Obstacle.WALL, 0.7, 0.4, 2.2, 0.0),
                Arguments.of(BlockType.STONE, Obstacle.WALL, 2.0, 1.0, 2.2, 0.0),
                Arguments.of(BlockType.STONE, Obstacle.EDGE, 0.7, 0.4, 4.1138, -3.0),
                Arguments.of(BlockType.STONE, Obstacle.EDGE, 1.7, 0.4, 10.0003, -3.0));
    }

    @ParameterizedTest
    @MethodSource("hits")
    void aSetbackTakesThePlayerAsFarAsTheHit(
            BlockType floor, Obstacle obstacle, double sideways, double upward, double farther, double higher) {
        WorldSession world = world(floor, obstacle);
        double top = START_Y - 1.0 + height(world, floor);

        SetbackPath path = pathAfterHit(world, top, sideways, upward);

        assertThat(path.end().x() - START_X).isCloseTo(farther, within(PRECISION));
        assertThat(path.end().y() - top).isCloseTo(higher, within(PRECISION));
        assertThat(path.end().z()).isEqualTo(Z);
    }

    @Test
    void aFallAtTheEndOfTheWayStillCounts() {
        WorldSession world = world(BlockType.STONE, Obstacle.EDGE);
        SetbackPosition end =
                pathAfterHit(world, START_Y, 0.7, 0.4).toEnd().positions().getLast();

        assertThat(end.fallen()).isGreaterThan(3.0);
    }

    // LivingEntity.travelInAir, each tick from where the one before ended
    @Test
    void aFallHasThePlaceOfEveryTickAsInVanilla() {
        WorldSession world = world(BlockType.STONE, Obstacle.NONE);
        Location from = new Location().position(START_X, START_Y + 40.0, Z);

        List<SetbackPosition> fall = new PendingKnockbacks().fall(from, 0.0, 0.0, false, ground(world));

        double y = from.y();
        double speed = 0.0;
        for (SetbackPosition place : fall) {
            y = Math.max(START_Y, y + speed);
            speed = (speed - 0.08) * 0.98F;
            assertThat(place.position().y()).isCloseTo(y, within(PRECISION));
            assertThat(place.lands()).isEqualTo(y == START_Y);
        }
        assertThat(y).isEqualTo(START_Y);
        assertThat(fall.getLast().fallen()).isEqualTo(40.0);
        assertThat(fall.getLast().motion()).isEqualTo(Vector3d.ZERO);
    }

    // the setback has put the player on the ground before the client may have the hit
    @Test
    void aHitDuringAFallGoesOnFromWhereTheFallWasByThen() {
        StandingGround ground = ground(world(BlockType.STONE, Obstacle.NONE));
        Location from = new Location().position(START_X, START_Y + 40.0, Z);
        Location end = new Location().position(START_X, START_Y, Z);
        PendingKnockbacks knockbacks = new PendingKnockbacks();
        List<SetbackPosition> fall = knockbacks.fall(from, 0.0, 0.0, false, ground);
        knockbacks.setbackStarted(false, 0);
        knockbacks.tick(hit(1, 10, 0.2, 0.01, 0.0), from, true);
        knockbacks.setBack(end, Vector3d.ZERO, 1);

        SetbackPosition place = knockbacks
                .simulateUntil(11 * TickRate.DEFAULT_INTERVAL, end, ground)
                .getLast();

        assertThat(place.position().x()).isCloseTo(START_X + 0.2, within(PRECISION));
        assertThat(place.position().y()).isCloseTo(fall.get(9).position().y() + 0.01, within(PRECISION));
        assertThat(place.motion().x()).isPositive();
    }

    @Test
    void aThrowLeavesNoTickOut() {
        List<SetbackPosition> onIce = throwOf(world(BlockType.ICE, Obstacle.NONE), 0.7, 0.4);

        double before = START_X;
        double step = 0.7;
        for (SetbackPosition place : onIce) {
            double moved = place.position().x() - before;
            assertThat(moved).isBetween(0.0, step + PRECISION);
            before = place.position().x();
            step = moved;
        }
        assertThat(onIce).hasSizeGreaterThan(40);
    }

    @Test
    void aHitDuringTheSetbackGoesOnFromWhereVanillaHasThePlayerByThen() {
        WorldSession world = world(BlockType.STONE, Obstacle.NONE);
        StandingGround ground = ground(world);
        Location from = new Location().position(START_X, START_Y, Z);
        PendingKnockbacks knockbacks = new PendingKnockbacks();
        knockbacks.tick(hit(1, 0, 1.2, 0.4, 0.0), from, false);
        List<SetbackPosition> first = knockbacks.simulate(from, ground);
        knockbacks.setbackStarted(false, 0);
        knockbacks.tick(hit(2, 6, 0.0, 0.4, 0.7), from, true);

        Vector3d end = knockbacks.simulate(from, ground).getLast().position();

        assertThat(first).isNotEmpty();
        assertThat(end.x() - START_X).isCloseTo(3.9371, within(PRECISION));
        assertThat(end.z() - Z).isCloseTo(6.1065, within(PRECISION));
    }

    @Test
    void aHitThatMayStillBeOnItsWayThrows() {
        WorldSession world = world(BlockType.STONE, Obstacle.NONE);
        Location from = new Location().position(START_X, START_Y, Z);
        Tick hit = Ticks.thrown(Ticks.standing(), Knockback.Kind.SET, 0.4, 0.4, 0.0, TriState.UNKNOWN);
        PendingKnockbacks knockbacks = new PendingKnockbacks();
        knockbacks.tick(hit, from, false);

        knockbacks.accepted(Vector3d.ZERO, hit.knockbacks().newestCertain());

        assertThat(knockbacks.simulate(from, ground(world))).isNotEmpty();
    }

    @Test
    void aHookPullsItsCatchAsFarAsInVanilla() {
        WorldSession world = world(BlockType.STONE, Obstacle.NONE);
        Location from = new Location().position(START_X, START_Y, Z);
        Tick tick = Ticks.standing();
        Knockback pull = tick.knockbacks().clear().add().set(1, Knockback.Kind.HOOK_PULL, TriState.TRUE);
        pull.source().set(START_X + 8.0, START_Y, Z);
        pull.hook().set(START_X, START_Y + 1.44, Z);
        PendingKnockbacks knockbacks = new PendingKnockbacks();
        knockbacks.tick(tick, from, false);

        Vector3d end = knockbacks.simulate(from, ground(world)).getLast().position();

        assertThat(end.x() - START_X).isCloseTo(1.7579, within(PRECISION));
    }

    private static Tick hit(int number, int sentTick, double x, double y, double z) {
        Tick tick = Ticks.standing();
        Knockback hit = tick.knockbacks().clear().add().set(number, Knockback.Kind.SET, TriState.TRUE);
        hit.sentAt(sentTick * TickRate.DEFAULT_INTERVAL);
        hit.motion().set(x, y, z);
        return tick;
    }

    private static WorldSession world(BlockType floor, Obstacle obstacle) {
        WorldSession world = new WorldSession(Release.V26_4);
        world.confirmed(() -> {
            world.groundChunk(0, 0);
            world.groundChunk(1, 0);
            world.groundChunk(0, 1);
        });
        world.confirmed(() -> {
            for (int x = 0; x < 32; x++) {
                world.block(x, 63, 8, floor);
            }
        });
        world.confirmed(() -> place(world, obstacle));
        return world;
    }

    private static void place(WorldSession world, Obstacle obstacle) {
        for (int x = 3; x < 32; x++) {
            for (int y = 61; y < 70; y++) {
                BlockType block = obstacle == Obstacle.EDGE ? BlockType.AIR : BlockType.STONE;
                boolean wall = obstacle == Obstacle.WALL && x == 4 && y >= 64;
                if (wall || obstacle == Obstacle.EDGE && y < 64) {
                    world.block(x, y, 8, block);
                }
            }
            if (obstacle == Obstacle.STEP && x >= 4) {
                world.block(x, 64, 8, BlockType.SMOOTH_STONE_SLAB);
            }
        }
    }

    private static double height(WorldSession world, BlockType floor) {
        return world.chunks().state(floor).collisionShape().boxes().getFirst().maxY();
    }

    private static StandingGround ground(WorldSession session) {
        PacketWorld world = session.world();
        return new StandingGround(
                new StandingQuery(world),
                new EntityColliders(
                        session.player().entities(), session.player().entities()::mayCollide),
                new ServerSurroundings(world, session.player().user().protocol()),
                world.border(),
                new PlayerSize(world.data()));
    }

    private static List<SetbackPosition> throwOf(WorldSession session, double sideways, double upward) {
        return pathAfterHit(session, START_Y, sideways, upward).positions();
    }

    private static SetbackPath pathAfterHit(WorldSession session, double y, double sideways, double upward) {
        Location from = new Location().position(START_X, y, Z);
        PendingKnockbacks knockbacks = new PendingKnockbacks();
        knockbacks.tick(hit(1, 0, sideways, upward, 0.0), from, false);
        return new SetbackPath(Vector3d.of(START_X, y, Z), knockbacks.simulate(from, ground(session)));
    }
}
