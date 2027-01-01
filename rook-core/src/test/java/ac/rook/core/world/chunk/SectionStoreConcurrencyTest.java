/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.world.TestChunks;
import ac.rook.core.world.block.ReleaseBlocks;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

// the one store a release has, read by the threads of many players at once. The test stores every chunk read, so no
// section is collected while the threads compare what they were given
class SectionStoreConcurrencyTest {

    private static final int SECTIONS = 24;

    // eight threads read the same chunks and chunks of their own in their own order: every content is one object
    @Test
    void givesEveryThreadOneObjectForOneContent() throws Exception {
        GameData data = HeadlessProtocol.data(Release.V26_4);
        TestChunks chunks = new TestChunks(data);
        SectionStore store = new SectionStore(ReleaseBlocks.of(data));
        Random random = new Random(13);
        List<byte[]> shared = new ArrayList<>();
        for (int chunk = 0; chunk < 6; chunk++) {
            shared.add(SectionStoreTest.encoded(
                    chunks, sections -> SectionStoreTest.fillRandomly(sections, store, random)));
        }
        int threads = 8;
        CyclicBarrier start = new CyclicBarrier(threads);
        ConcurrentHashMap<Integer, Section> first = new ConcurrentHashMap<>();
        List<Section> others = Collections.synchronizedList(new ArrayList<>());
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        List<Future<Integer>> results = new ArrayList<>();
        for (int thread = 0; thread < threads; thread++) {
            long seed = thread;
            byte[] own = SectionStoreTest.encoded(
                    chunks, sections -> SectionStoreTest.fillRandomly(sections, store, new Random(100 + seed)));
            results.add(executor.submit(() -> {
                List<Integer> order = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
                Collections.shuffle(order, new Random(seed));
                start.await();
                int differing = 0;
                for (int round = 0; round < 20; round++) {
                    for (int chunk : order) {
                        List<Section> sections = SectionStoreTest.read(store, chunks, data, shared.get(chunk));
                        for (int index = 0; index < SECTIONS; index++) {
                            Section known = first.putIfAbsent(chunk * SECTIONS + index, sections.get(index));
                            differing += known != null && known != sections.get(index) ? 1 : 0;
                        }
                    }
                    others.addAll(SectionStoreTest.read(store, chunks, data, own));
                }
                return differing;
            }));
        }
        int differing = 0;
        for (Future<Integer> result : results) {
            differing += result.get(60, TimeUnit.SECONDS);
        }
        executor.shutdown();
        assertThat(differing).isZero();
        assertThat(others).isNotEmpty();
    }
}
