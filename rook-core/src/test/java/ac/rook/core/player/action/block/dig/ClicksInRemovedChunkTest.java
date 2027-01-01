/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig;

import ac.rook.core.check.impl.block.breaking.aim.BreakRaycast;
import ac.rook.core.check.impl.block.breaking.order.BreakAbort;
import ac.rook.core.check.impl.block.breaking.order.BreakOrder;
import ac.rook.core.check.impl.block.breaking.order.BreakRepeat;
import ac.rook.core.check.impl.block.fastbreak.FastBreakSpeed;
import ac.rook.core.check.impl.block.place.PlacePoint;
import ac.rook.core.check.impl.block.place.PlaceRaycast;
import ac.rook.core.check.impl.packet.hands.swing.SwingAlone;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Consumer;

import static ac.rook.core.player.action.block.dig.DigSession.AT_DIRT;
import static ac.rook.core.player.action.block.dig.DigSession.X;
import static ac.rook.core.player.action.block.dig.DigSession.Y;
import static ac.rook.core.player.action.block.dig.DigSession.Z;
import static org.assertj.core.api.Assertions.assertThat;

// a client with Bobby still shows the chunk, and clicks there as before
class ClicksInRemovedChunkTest {

    private static final int DIRT_TICKS = 16; // by hand, with the tick of its start
    private static final List<CheckInfo> CHECKS = List.of(
            PlaceRaycast.INFO,
            PlacePoint.INFO,
            BreakRaycast.INFO,
            BreakOrder.INFO,
            BreakAbort.INFO,
            BreakRepeat.INFO,
            FastBreakSpeed.INFO,
            SwingAlone.INFO);

    private final DigSession session = new DigSession(Release.V26_4);

    @BeforeEach
    void lookAtTheDirt() {
        load();
        session.look(AT_DIRT);
        session.tickEnd();
    }

    @Test
    void aUseReachesTheServerWithoutAFlag() {
        unload();
        assertThat(usesReachingTheServer(this::use)).isOne();
        assertThat(flagged()).isEmpty();
    }

    @Test
    void aWholeBreakReachesTheServerWithoutAFlag() {
        unload();
        assertThat(breaksReachingTheServer(() -> breakIn(DIRT_TICKS))).isEqualTo(2);
        assertThat(flagged()).isEmpty();
    }

    @Test
    void aBreakMayGoOnInTheChunkSentAgain() {
        unload();
        start();
        load();
        for (int tick = 2; tick < DIRT_TICKS; tick++) {
            session.swing();
            tick();
        }
        session.finish(X, Y, Z, Direction.NORTH);
        session.swing();
        tick();
        assertThat(flagged()).isEmpty();
    }

    @Test
    void aFastBreakFlags() {
        unload();
        start();
        session.finish(X, Y, Z, Direction.NORTH);
        session.swing();
        tick();
        assertThat(session.level(FastBreakSpeed.INFO)).isPositive();
    }

    @Test
    void aClickWhereNoBlockWasFlags() {
        session.world().confirmed(() -> session.world().block(X, Y, Z, BlockType.AIR));
        unload();
        use();
        tick();
        assertThat(flagged()).contains(PlaceRaycast.INFO);
    }

    // no client reaches it, whatever it shows
    @Test
    void aClickFarAwayFlags() {
        int far = X + (4 << 4);
        session.start(far, Y, Z, Direction.NORTH);
        session.use(far, Y, Z, Direction.NORTH);
        assertThat(flagged()).contains(BreakRaycast.INFO, PlaceRaycast.INFO);
    }

    private void load() {
        session.world().confirmed(() -> {
            session.world().groundChunk(0, 0);
            session.world().block(X, Y, Z, BlockType.DIRT);
        });
    }

    private void unload() {
        session.world().confirmed(() -> session.world().forget(0, 0));
    }

    private void start() {
        session.start(X, Y, Z, Direction.NORTH);
        session.swing();
        tick();
    }

    private void tick() {
        session.tickEnd();
        session.world().confirmed(() -> {});
    }

    private void use() {
        session.session().send(Play.Serverbound.USE_ITEM_ON, ClicksInRemovedChunkTest::useOfTheDirt);
    }

    private static void useOfTheDirt(UseItemOn packet) {
        packet.hand(InteractionHand.MAIN_HAND);
        packet.hitResult(
                BlockHitResult.of(new BlockPosition(X, Y, Z), Direction.NORTH, new Vector3f(0.5F, 0.5F, 0.0F)));
        packet.sequence(1);
    }

    private void breakIn(int ticks) {
        start();
        for (int tick = 1; tick < ticks; tick++) {
            if (tick == ticks - 1) {
                session.finish(X, Y, Z, Direction.NORTH);
            }
            session.swing();
            tick();
        }
    }

    private List<CheckInfo> flagged() {
        return CHECKS.stream().filter(check -> session.level(check) > 0).toList();
    }

    private long usesReachingTheServer(Runnable clicks) {
        return reachingTheServer(Play.Serverbound.USE_ITEM_ON, ClicksInRemovedChunkTest::useOfTheDirt, clicks);
    }

    private long breaksReachingTheServer(Runnable clicks) {
        return reachingTheServer(
                Play.Serverbound.PLAYER_ACTION,
                packet -> {
                    packet.action(PlayerAction.Action.START_DESTROY_BLOCK);
                    packet.position(new BlockPosition(X, Y, Z));
                    packet.direction(Direction.NORTH);
                },
                clicks);
    }

    private <P extends Packet> long reachingTheServer(PacketType<P> type, Consumer<P> fields, Runnable clicks) {
        byte id = session.session().written(type, fields)[0];
        int before = session.session().toServer().size();
        clicks.run();
        tick();
        List<byte[]> toServer = session.session().toServer();
        return toServer.subList(before, toServer.size()).stream()
                .filter(packet -> packet[0] == id)
                .count();
    }
}
