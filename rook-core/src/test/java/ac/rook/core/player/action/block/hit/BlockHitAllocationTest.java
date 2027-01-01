/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.block.dig.DigSession;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.vector.Vector3f;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockHitResult;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.hand.InteractionHand;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

class BlockHitAllocationTest {

    private static final com.sun.management.ThreadMXBean THREADS =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final int WARM = 5_000;
    private static final int BATCHES = 10;
    private static final int BATCH = 1_000;
    private static final int X = 0;
    private static final int Y = 64;
    private static final int Z = 2;

    @Test
    void aDigTickAllocatesNothing() {
        assertThat(leastBatch(Release.V26_4, (_, _) -> {}, BlockHitAllocationTest::digTick))
                .isZero();
        assertThat(leastBatch(Release.V1_21_4, (_, _) -> {}, BlockHitAllocationTest::digTick))
                .isZero();
    }

    @Test
    void aBlockCastAllocatesNothing() {
        assertThat(leastBatch(Release.V26_4, BlockHitAllocationTest::use, BlockHitAllocationTest::cast))
                .isZero();
        assertThat(leastBatch(Release.V1_21_4, BlockHitAllocationTest::use, BlockHitAllocationTest::cast))
                .isZero();
    }

    private static TriState digTick(RookPlayer player) {
        player.trackers().dig().tickEnd();
        player.trackers().blockHit().tickEnd(0L);
        return player.blockHits().digPick().couldPick();
    }

    private static void use(RookPlayer player, UseItemOn use) {
        player.trackers().blockHit().useItemOn(use);
    }

    private static TriState cast(RookPlayer player) {
        player.trackers().blockHit().tickEnd(0L);
        return player.blockHits().get(0).hitsFace();
    }

    private static long leastBatch(Release release, BiConsumer<RookPlayer, UseItemOn> before, Measured measured) {
        DigSession session = new DigSession(release);
        session.placed(X, Y, Z, BlockType.DIRT);
        session.look(DigSession.toward(X, Y, Z, Direction.NORTH));
        session.start(X, Y, Z, Direction.NORTH);
        session.swing();
        session.tickEnd();
        session.acked();
        session.swing();
        session.tickEnd();
        UseItemOn use = session.session().packet(Play.Serverbound.USE_ITEM_ON, packet -> {
            packet.hand(InteractionHand.MAIN_HAND);
            packet.hitResult(
                    BlockHitResult.of(new BlockPosition(X, Y, Z), Direction.NORTH, new Vector3f(0.5F, 0.5F, 0.0F)));
        });
        long[] batches = new long[BATCHES];
        for (int round = 0; round < WARM + BATCHES * BATCH; round++) {
            long bytes = measure(session, player -> before.accept(player, use), measured);
            if (round >= WARM) {
                batches[(round - WARM) / BATCH] += bytes;
            }
        }
        System.out.println(
                "Block hits on " + release + ", bytes in each batch of " + BATCH + ": " + Arrays.toString(batches));
        return Arrays.stream(batches).min().orElseThrow();
    }

    private static long measure(DigSession session, Consumer<RookPlayer> before, Measured measured) {
        long[] bytes = new long[1];
        TriState[] result = new TriState[1];
        session.session().onPlayerThread(player -> {
            before.accept(player);
            long start = THREADS.getCurrentThreadAllocatedBytes();
            result[0] = measured.run(player);
            bytes[0] = THREADS.getCurrentThreadAllocatedBytes() - start;
        });
        assertThat(result[0]).isEqualTo(TriState.TRUE);
        return bytes[0];
    }

    private interface Measured {
        TriState run(RookPlayer player);
    }
}
