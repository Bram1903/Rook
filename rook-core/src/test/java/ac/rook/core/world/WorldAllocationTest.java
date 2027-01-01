/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world;

import ac.rook.core.state.TriState;
import ac.rook.core.world.chunk.Chunk;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

// the bytes Rook allocates on the player's thread for what the world costs at its most frequent, and how long each
// takes, printed: the pings and pongs around them are not counted. A chunk packet is ChunkPacketCostTest's
class WorldAllocationTest {

    // PendingBlocks.PendingBlock: a 12 byte header, a reference, four ints and a long
    private static final long WALL_HIT = 48;
    private static final com.sun.management.ThreadMXBean THREADS =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    private final WorldSession world = new WorldSession(Release.V26_4);
    private final PacketWorld packetWorld = world.world();

    WorldAllocationTest() {
        world.confirmed(() -> world.groundChunk(0, 0));
    }

    @Test
    void allocatesNothingForAQuery() {
        Box air = new Box(5.3, 64.0, 5.3, 5.9, 65.8, 5.9);
        Box ground = new Box(5.3, 62.5, 5.3, 5.9, 64.3, 5.9);
        for (int warm = 0; warm < 50_000; warm++) {
            query(air, ground);
        }
        long least = Long.MAX_VALUE;
        for (int batch = 0; batch < 10; batch++) {
            long before = THREADS.getCurrentThreadAllocatedBytes();
            for (int query = 0; query < 1_000; query++) {
                query(air, ground);
            }
            least = Math.min(least, THREADS.getCurrentThreadAllocatedBytes() - before);
        }
        System.out.println("query of a player's box: " + least / 3_000.0 + " bytes a query");
        assertThat(packetWorld.query().box(air).containsAnySolid().result()).isEqualTo(TriState.FALSE);
        assertThat(packetWorld.query().box(ground).containsAnySolid().result()).isEqualTo(TriState.TRUE);
        assertThat(least).isZero();
        System.out.println("query of a player's box in air: "
                + nanosEach(
                        () -> packetWorld.query().box(air).containsAnySolid().result()) + " ns, in terrain: "
                + nanosEach(
                        () -> packetWorld.query().box(ground).containsAnySolid().result()) + " ns");
    }

    private void query(Box air, Box ground) {
        packetWorld.query().box(air).containsAnySolid().result();
        packetWorld.query().box(ground).containsAnySolid().result();
        packetWorld.query().box(ground).containsUnloadedBlock().result();
    }

    @Test
    void allocatesNothingForABlockRead() {
        for (int warm = 0; warm < 50_000; warm++) {
            packetWorld.block(warm & 15, 60 + (warm & 7), 5);
        }
        long least = Long.MAX_VALUE;
        for (int batch = 0; batch < 10; batch++) {
            long before = THREADS.getCurrentThreadAllocatedBytes();
            for (int read = 0; read < 1_000; read++) {
                packetWorld.block(read & 15, 60 + (read & 7), 5);
            }
            least = Math.min(least, THREADS.getCurrentThreadAllocatedBytes() - before);
        }
        System.out.println("block read: " + least / 1_000.0 + " bytes a read");
        assertThat(least).isZero();
        System.out.println("block read: " + nanosEach(() -> packetWorld.block(7, 60, 5)) + " ns");
    }

    // each change of a burst stores its entry and nothing more, its write queued once on the ping after them
    @Test
    void allocatesAChangeForItsEntryAlone() {
        Chunk chunk = packetWorld.chunks().chunk(0, 0);
        int stone = world.chunks().id(BlockType.STONE);
        long[] bytes = new long[20_000];
        for (int burst = 0; burst < 20; burst++) {
            int[] pings = world.serverTick(() -> {});
            for (int change = 0; change < 1_000; change++) {
                long before = THREADS.getCurrentThreadAllocatedBytes();
                packetWorld.pending().add(chunk, change & 15, 40 + (change >> 8), change >> 4 & 15, stone);
                bytes[burst * 1_000 + change] = THREADS.getCurrentThreadAllocatedBytes() - before;
            }
            world.receive(pings);
            world.receive(world.serverTick(() -> {}));
        }
        long[] counted = Arrays.copyOfRange(bytes, 10_000, 20_000);
        long over = Arrays.stream(counted).filter(each -> each > WALL_HIT).count();
        System.out.println("block change: " + Arrays.stream(counted).min().orElseThrow() + " to "
                + Arrays.stream(counted).max().orElseThrow() + " bytes, " + over + " of " + counted.length
                + " over its entry of " + WALL_HIT);
        assertThat(Arrays.stream(counted).filter(each -> each == WALL_HIT).count())
                .isGreaterThan(counted.length / 2);
        assertThat(over).isLessThanOrEqualTo(counted.length / 100);
    }

    private static double nanosEach(Runnable read) {
        for (int warm = 0; warm < 200_000; warm++) {
            read.run();
        }
        long start = System.nanoTime();
        for (int each = 0; each < 1_000_000; each++) {
            read.run();
        }
        return (System.nanoTime() - start) / 1_000_000.0;
    }
}
