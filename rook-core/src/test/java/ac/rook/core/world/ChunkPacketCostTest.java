/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world;

import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.packet.play.clientbound.world.chunk.LevelChunkWithLight;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

// what a chunk packet costs on the player's thread, its bytes asserted and its time printed, handed to the tracker as
// the client's connection reads it
class ChunkPacketCostTest {

    // what one allocates with -XX:-DoEscapeAnalysis, since how much the compiler removes differs between runs. One
    // whose sections are not shared allocates 20 KB
    private static final long KNOWN_CHUNK = 256;
    private static final com.sun.management.ThreadMXBean THREADS =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private static final RookProtocol ROOK_PROTOCOL = HeadlessProtocol.start(
                    Logger.getLogger(ChunkPacketCostTest.class.getName()))
            .protocol();

    private final WorldSession world = new WorldSession(Release.V26_4);

    // a chunk whose every section the store holds already costs the chunk and its arrays; one whose sections are all
    // new copies each section's palette and longs as well
    @Test
    void measuresAChunkPacketWithEverySectionKnownAndWithNone() {
        TestChunks chunks = world.chunks();
        LevelChunkWithLight known = chunks.sent(ROOK_PROTOCOL, 0, 0, sections -> fillRandomly(sections, chunks, 0));
        List<LevelChunkWithLight> unknown = new ArrayList<>();
        for (int chunk = 0; chunk < 400; chunk++) {
            int seed = chunk + 1;
            unknown.add(chunks.sent(ROOK_PROTOCOL, 0, 0, sections -> fillRandomly(sections, chunks, seed)));
        }
        WorldTracker tracker = world.player().trackers().world();
        long[] knownBytes = new long[1_000];
        long knownNanos = 0;
        long knownMedian = Long.MAX_VALUE;
        for (int round = 0; round < 4; round++) {
            knownNanos = 0;
            for (int read = 0; read < knownBytes.length; read++) {
                long before = THREADS.getCurrentThreadAllocatedBytes();
                long start = System.nanoTime();
                tracker.levelChunkWithLight(known, SentContext.SENT);
                knownNanos += System.nanoTime() - start;
                knownBytes[read] = THREADS.getCurrentThreadAllocatedBytes() - before;
                receiveEvery(read);
            }
            knownMedian = median(knownBytes);
        }
        long[] newBytes = new long[unknown.size()];
        long newNanos = 0;
        for (int read = 0; read < unknown.size(); read++) {
            long before = THREADS.getCurrentThreadAllocatedBytes();
            long start = System.nanoTime();
            tracker.levelChunkWithLight(unknown.get(read), SentContext.SENT);
            newNanos += System.nanoTime() - start;
            newBytes[read] = THREADS.getCurrentThreadAllocatedBytes() - before;
            receiveEvery(read);
        }
        System.out.println("chunk packet, every section known: " + knownMedian + " bytes, "
                + knownNanos / knownBytes.length / 1_000.0 + " us; every section new: " + median(newBytes)
                + " bytes, " + newNanos / unknown.size() / 1_000.0 + " us");
        assertThat(knownMedian).isLessThanOrEqualTo(KNOWN_CHUNK);
    }

    private void receiveEvery(int read) {
        if (read % 100 == 99) {
            world.receive(world.serverTick(() -> {}));
        }
    }

    // stone below, and above it sections of a few random states each, which seed makes differ from chunk to chunk
    private static void fillRandomly(List<ChunkSection> sections, TestChunks chunks, int seed) {
        Random own = new Random(seed);
        for (int index = 0; index < sections.size(); index++) {
            ChunkSection section = sections.get(index);
            if (index < 4) {
                fill(section, chunks.state(BlockType.STONE));
                continue;
            }
            if (index > 12) {
                continue;
            }
            BlockState first = chunks.state(BlockType.DIRT);
            BlockState second = chunks.state(own.nextBoolean() ? BlockType.GRASS_BLOCK : BlockType.GRAVEL);
            for (int place = 0; place < 4096; place++) {
                BlockState state = own.nextInt(4) == 0 ? second : first;
                section.blockStates().set(place & 15, place >> 8, place >> 4 & 15, state);
            }
        }
    }

    private static void fill(ChunkSection section, BlockState state) {
        for (int place = 0; place < 4096; place++) {
            section.blockStates().set(place & 15, place >> 8, place >> 4 & 15, state);
        }
    }

    private static long median(long[] values) {
        long[] sorted = values.clone();
        Arrays.sort(sorted);
        return sorted[sorted.length / 2];
    }
}
