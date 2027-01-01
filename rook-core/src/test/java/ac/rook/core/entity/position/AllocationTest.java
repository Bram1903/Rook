/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.PlaySession;
import ac.rook.core.entity.Entities;
import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.player.list.PlayerInfoUpdate.Action;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.movement.DeltaStep;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AllocationTest {

    private static final long LINEAR_MOVE = 48; // EntityUpdate.Move
    private static final long TWO_STEP_MOVE = 144; // EntityUpdate.SteppedMove, SteppedPath, double[6], int[2]
    private static final long BOX = 64; // Box

    private static final Rotation ROTATION = new Rotation(0.0F, 0.0F);
    private static final Vector3d DELTA = Vector3d.of(0.25, 0.0, 0.0);
    private static final List<DeltaStep> TWO_STEPS =
            List.of(DeltaStep.of(Vector3d.of(0.125, 0.0, 0.0), 1), DeltaStep.of(Vector3d.of(0.125, 0.0, 0.0), 1));
    private static final com.sun.management.ThreadMXBean THREADS =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final long TICK_NANOS = 50_000_000L;
    private static final int MOVES = 4_000;

    private long nanos;

    @Test
    void movesAMobOfOneReleaseForItsUpdateAlone() {
        assertMoves(
                "a zombie on 1.21.11",
                bytesEachMove(Release.V1_21_11, EntityType.ZOMBIE, 3, 2, MOVES, MOVES / 2, false),
                LINEAR_MOVE);
    }

    @Test
    void movesAPlayerOf264ForItsUpdateAlone() {
        long[] below = bytesEachMove(Release.V26_4, EntityType.PLAYER, 1, 400, EntityUpdates.MAX_STORED, 0, true);
        assertMoves("a player on 26.4 below 16 stored", below, TWO_STEP_MOVE);
        long[] past = bytesEachMove(Release.V26_4, EntityType.PLAYER, 1, 2, MOVES, MOVES / 2, true);
        assertMoves("a player on 26.4 past 16 stored", past, TWO_STEP_MOVE);
    }

    @Test
    void readsABoxForTheBoxAlone() {
        PlaySession session = new PlaySession(Release.V26_4);
        add(session, 1, EntityType.ZOMBIE, 0.0);
        TrackedEntity entity = session.player().entities().entity(1);
        long[] rounds = new long[4];
        for (int read = 0; read < 10_000 * rounds.length; read++) {
            session.tickEnd();
            long before = THREADS.getCurrentThreadAllocatedBytes();
            entity.boundingBox();
            long after = THREADS.getCurrentThreadAllocatedBytes();
            rounds[read / 10_000] += after - before;
        }
        // the first round warms up, and the JVM allocates on this thread once as it compiles a class with strings
        long least = Arrays.stream(rounds).skip(1).min().orElseThrow();
        System.out.println("boundingBox(): " + least / 10_000.0 + " bytes a read");
        assertThat(least / 10_000.0).isLessThanOrEqualTo(BOX);
    }

    @Test
    void allocatesNothingNear() {
        PlaySession session = new PlaySession(Release.V26_4);
        for (int id = 0; id < 100; id++) {
            add(session, id, EntityType.ZOMBIE, id * 2.0);
        }
        Entities entities = session.player().entities();
        List<TrackedEntity> near = new ArrayList<>(100);
        Box ray = new Box(0.0, 60.0, -1.0, 20.0, 70.0, 1.0);
        for (int warm = 0; warm < 20_000; warm++) {
            near.clear();
            entities.near(ray, near);
        }
        long before = THREADS.getCurrentThreadAllocatedBytes();
        for (int call = 0; call < 10_000; call++) {
            near.clear();
            entities.near(ray, near);
        }
        long bytes = THREADS.getCurrentThreadAllocatedBytes() - before;
        System.out.println("near over 100 entities, 11 met: " + bytes / 10_000.0 + " bytes a call");
        assertThat(near).hasSize(11);
        assertThat(bytes).isZero();
    }

    // the thread's count takes the end of its allocation buffer at the rare move that refills it, which -XX:-UseTLAB
    // shows is no object
    private static void assertMoves(String moved, long[] bytes, long update) {
        long over = Arrays.stream(bytes).filter(each -> each > update).count();
        System.out.println(
                "Move of " + moved + ": " + Arrays.stream(bytes).min().orElseThrow() + " to "
                        + Arrays.stream(bytes).max().orElseThrow() + " bytes, " + over + " of " + bytes.length
                        + " over its update of " + update);
        assertThat(Arrays.stream(bytes).filter(each -> each == update).count()).isGreaterThan(bytes.length / 2);
        assertThat(over).isLessThanOrEqualTo(bytes.length / 1_000);
    }

    private long[] bytesEachMove(
            Release release,
            EntityType type,
            int ticksApart,
            int entities,
            int moves,
            int firstCounted,
            boolean steps) {
        PlaySession session = new PlaySession(release);
        RookPlayer player = session.player();
        long[] bytes = new long[(entities - entities / 2) * (moves - firstCounted)];
        int counted = 0;
        for (int id = 0; id < entities; id++) {
            add(session, id, type, 0.0);
            TrackedEntity entity = player.entities().entity(id);
            for (int move = 0; move < moves; move++) {
                session.advanceTo(nanos += TICK_NANOS);
                session.serverTickStart();
                int ping = (int) player.transactions().lastTransactionSent();
                int tick = (int) player.ticks().count() + 1;
                long before = THREADS.getCurrentThreadAllocatedBytes();
                entity.position()
                        .update(
                                steps
                                        ? entity.position().codec().move(TWO_STEPS, false, ROTATION, ping, tick)
                                        : entity.position()
                                                .codec()
                                                .move(DELTA.x(), DELTA.y(), DELTA.z(), ROTATION, ping, tick));
                long after = THREADS.getCurrentThreadAllocatedBytes();
                if (id >= entities / 2 && move >= firstCounted) {
                    bytes[counted++] = after - before;
                }
                session.sendToClient();
                session.serverTickEnd();
                List<Integer> pings = session.pings();
                session.pong(pings.get(pings.size() - 2));
                session.pong(pings.get(pings.size() - 1));
                for (int ended = 0; ended < ticksApart; ended++) {
                    session.tickEnd();
                }
            }
        }
        return bytes;
    }

    private void add(PlaySession session, int id, EntityType type, double x) {
        session.advanceTo(nanos += TICK_NANOS);
        session.serverTickStart();
        UUID uniqueId = new UUID(5, id);
        session.sendPlayerInfo(uniqueId, GameMode.SURVIVAL, Action.ADD_PLAYER);
        session.sendToClient(Play.Clientbound.ADD_ENTITY, add -> {
            add.entityId(id);
            add.uuid(uniqueId);
            add.entityType(type);
            add.position(Vector3d.of(x, 64.0, 0.0));
            add.rotation(ROTATION);
            add.motion(Vector3d.of(0.0, 0.0, 0.0));
        });
        session.serverTickEnd();
        List<Integer> pings = session.pings();
        session.pong(pings.get(pings.size() - 2));
        session.pong(pings.get(pings.size() - 1));
    }
}
