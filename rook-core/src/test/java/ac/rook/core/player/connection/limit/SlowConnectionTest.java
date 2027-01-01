/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.limit;

import ac.rook.core.PlaySession;
import ac.rook.core.check.ViolationLog;
import ac.rook.core.check.registry.CheckRegistry;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.config.RookConfig;
import ac.rook.core.mitigation.limit.LimitLog;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

// a vanilla client that stands still behind a slow or broken connection, with every check and limit as shipped
class SlowConnectionTest {

    private static final long TICK = 50_000_000L;
    private static final int SECOND = 20;
    private static final int STALL = 5 * SECOND;
    private static final int KEEP_ALIVE = 15 * SECOND; // ServerCommonPacketListenerImpl.keepConnectionAlive
    private static final int CHUNK_BATCH = 7;
    private static final int MAX_CAUGHT_UP = 10; // DeltaTracker.Timer, the ticks a client runs in one frame
    private static final int POSITION_REMINDER = 20; // LocalPlayer.sendPosition
    private static final Vector3d SPAWN = Vector3d.of(0.5, 64.0, 0.5);
    private static final Rotation LOOKING = new Rotation(0.0F, 0.0F);

    private final LimitLog log = new LimitLog();
    private final ViolationLog violations = new ViolationLog();
    private final PlaySession session = session();
    private final WorldSession world = new WorldSession(session);
    private final Queue<Sent> toClient = new ArrayDeque<>();
    private final Queue<Sent> toServer = new ArrayDeque<>();
    private long now;
    private int pings;
    private int clientTicks;
    private long longestSilence;

    @BeforeEach
    void join() {
        world.confirmed(() -> world.groundChunk(0, 0));
        session.sendToClient(Play.Clientbound.PLAYER_POSITION, teleport -> {
            teleport.id(1);
            teleport.position(SPAWN);
            teleport.motion(Vector3d.of(0.0, 0.0, 0.0));
            teleport.rotation(LOOKING);
            teleport.relatives(Set.of());
        });
        session.send(Play.Serverbound.ACCEPT_TELEPORTATION, accept -> {
            accept.id(1);
            accept.position(SPAWN);
            accept.rotation(LOOKING);
        });
        session.send(Play.Serverbound.PLAYER_LOADED, _ -> {});
        now = session.nanos() / TICK;
        pings = session.pings().size();
    }

    @ParameterizedTest
    @EnumSource
    void aStallOfFiveSecondsClosesAndFlagsNobody(Stall stall) {
        play(20 * SECOND, 2, null);
        play(STALL, 2, stall);
        assertStalled(stall);
        play(20 * SECOND, 2, null);

        assertStillPlays();
    }

    @ParameterizedTest
    @EnumSource
    void aStallOfFiveSecondsAtASecondOfLatencyClosesAndFlagsNobody(Stall stall) {
        play(20 * SECOND, 10, null);
        play(STALL, 10, stall);
        assertStalled(stall);
        play(20 * SECOND, 10, null);

        assertStillPlays();
    }

    @Test
    void aLatencyOfASecondReachesNoLimitAndFlagsNobody() {
        play(120 * SECOND, 10, null);

        assertStillPlays();
        assertThat(log.alerted()).isEmpty();
        assertThat(session.player().latency().ping()).isBetween(950, 1_050);
    }

    // else the connection was never as bad as the test says
    private void assertStalled(Stall stall) {
        if (stall != Stall.SERVER) {
            assertThat(longestSilence).isGreaterThan((STALL - SECOND) * TICK);
        }
    }

    private void assertStillPlays() {
        assertThat(session.closed()).isNull();
        assertThat(violations.lines()).isEmpty();
        assertThat(log.alerted()).noneMatch(alert -> alert.contains("DISCONNECT"));
        assertThat(session.player().latency().silence(session.nanos())).isLessThan(2 * SECOND * TICK);
    }

    // ticks of a connection that takes that many ticks each way
    private void play(int ticks, int latency, Stall stall) {
        long resumes = now + ticks;
        for (int tick = 0; tick < ticks && session.closed() == null; tick++) {
            now++;
            session.advanceTo(now * TICK);
            if (stall != Stall.SERVER) {
                serverTick(stall == Stall.NETWORK || stall == Stall.TO_CLIENT ? resumes : now + latency);
            }
            if (stall != Stall.CLIENT) {
                clientTick(stall == Stall.NETWORK || stall == Stall.TO_SERVER ? resumes : now + latency);
            }
            receive(toServer);
        }
        if (stall == Stall.CLIENT) {
            for (int tick = 0; tick < MAX_CAUGHT_UP; tick++) {
                clientTick(now + latency);
            }
        }
    }

    private void serverTick(long arrives) {
        session.serverTickStart();
        if (session.closed() != null) {
            return;
        }
        longestSilence = Math.max(longestSilence, session.player().latency().silence(session.nanos()));
        if (now % KEEP_ALIVE == 0) {
            sendKeepAlive(now, arrives);
        }
        if (now % CHUNK_BATCH == 0) {
            sendChunkBatch(arrives);
        }
        session.serverTickEnd();
        while (pings < session.pings().size()) {
            int ping = session.pings().get(pings++);
            replies(arrives, () -> session.pong(ping));
        }
    }

    private void sendKeepAlive(long id, long arrives) {
        session.sendToClient(Play.Clientbound.KEEP_ALIVE, packet -> packet.id(id));
        replies(arrives, () -> session.send(Play.Serverbound.KEEP_ALIVE, packet -> packet.id(id)));
    }

    private void sendChunkBatch(long arrives) {
        session.sendToClient(Play.Clientbound.CHUNK_BATCH_FINISHED, packet -> packet.batchSize(1));
        replies(arrives, () -> session.send(Play.Serverbound.CHUNK_BATCH_RECEIVED, _ -> {}));
    }

    private void replies(long arrives, Runnable reply) {
        toClient.add(new Sent(arrives, () -> toServer.add(new Sent(0, reply))));
    }

    private void clientTick(long arrives) {
        receive(toClient);
        for (Sent reply : toServer) {
            reply.arrives = reply.arrives == 0 ? arrives : reply.arrives;
        }
        boolean reminds = ++clientTicks % POSITION_REMINDER == 0;
        toServer.add(new Sent(arrives, () -> {
            if (reminds) {
                session.send(Play.Serverbound.MOVE_PLAYER_POS, move -> {
                    move.position(SPAWN);
                    move.onGround(true);
                });
            }
            session.tickEnd();
        }));
    }

    private void receive(Queue<Sent> sent) {
        while (!sent.isEmpty() && sent.element().arrives <= now && session.closed() == null) {
            sent.remove().received.run();
        }
    }

    private PlaySession session() {
        CheckRegistry registry = CheckRegistry.standard();
        ConfigHolder config = new ConfigHolder(RookConfig.defaults(registry));
        return new PlaySession(Release.V26_4, registry, config, violations, log, log, true);
    }

    // who sends or receives nothing for a while
    private enum Stall {
        NETWORK,
        TO_CLIENT,
        TO_SERVER,
        CLIENT,
        SERVER
    }

    private static final class Sent {

        private final Runnable received;
        private long arrives;

        private Sent(long arrives, Runnable received) {
            this.arrives = arrives;
            this.received = received;
        }
    }
}
