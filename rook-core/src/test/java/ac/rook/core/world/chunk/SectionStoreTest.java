/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.world.TestChunks;
import ac.rook.core.world.block.ReleaseBlocks;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.headless.HeadlessProtocol;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.chunk.LevelChunkWithLight;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.level.chunk.ChunkSection;
import ac.rook.protocol.world.level.chunk.PalettedContainer;
import org.junit.jupiter.api.Test;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

// sections read through the library's view of a chunk packet, as a client's connection reads them
class SectionStoreTest {

    static final RookProtocol ROOK_PROTOCOL = HeadlessProtocol.start(Logger.getLogger(SectionStoreTest.class.getName()))
            .protocol();
    private static final int SECTIONS = 24;

    @Test
    void readsEveryStateAsTheProtocolReadsIt() {
        for (Release release : List.of(Release.V1_21_4, Release.V1_21_11, Release.V26_4)) {
            GameData data = HeadlessProtocol.data(release);
            TestChunks chunks = new TestChunks(data);
            SectionStore store = new SectionStore(ReleaseBlocks.of(data));
            Random random = new Random(release.protocol().number());
            int count = release.equals(Release.V1_21_11) ? 1_200 : 10_000;
            int[] differing = new int[1];
            int[] ids = new int[4096];
            for (int read = 0; read < count; read += SECTIONS) {
                LevelChunkWithLight sent =
                        chunks.sent(ROOK_PROTOCOL, 0, 0, sections -> fillRandomly(sections, store, random));
                sent.sections(chunks.overworld(), (_, view) -> {
                    PalettedContainer<BlockState> states = view.blockStates();
                    Section section = store.section(states);
                    states.copyIds(ids);
                    for (int index = 0; index < 4096; index++) {
                        int x = index & 15;
                        int z = index >> 4 & 15;
                        int y = index >> 8;
                        differing[0] += section.stateId(x, y, z) != ids[index] ? 1 : 0;
                    }
                    // copyIds gives what get gives at every place, which a few places of each section show
                    for (int place = 0; place < 16; place++) {
                        int x = random.nextInt(16);
                        int y = random.nextInt(16);
                        int z = random.nextInt(16);
                        boolean same =
                                store.kinds().state(section.stateId(x, y, z)).equals(states.get(x, y, z));
                        differing[0] += same ? 0 : 1;
                    }
                });
            }
            assertThat(differing[0]).as(release.name()).isZero();
        }
    }

    @Test
    void givesPlayersSentTheSameChunkTheSameObjects() {
        GameData data = HeadlessProtocol.data(Release.V26_4);
        TestChunks chunks = new TestChunks(data);
        SectionStore store = new SectionStore(ReleaseBlocks.of(data));
        Random random = new Random(7);
        byte[] bytes = encoded(chunks, sections -> fillRandomly(sections, store, random));
        List<Section> first = read(store, chunks, data, bytes);
        List<Section> second = read(store, chunks, data, bytes);
        for (int index = 0; index < SECTIONS; index++) {
            assertThat(second.get(index)).isSameAs(first.get(index));
        }
        // a section of one state is one object a state, whoever is sent it
        List<Section> stone = read(store, chunks, data, encoded(chunks, sections -> fill(sections.get(3), chunks)));
        List<Section> moreStone = read(store, chunks, data, encoded(chunks, sections -> fill(sections.get(9), chunks)));
        assertThat(moreStone.get(9)).isSameAs(stone.get(3));
        assertThat(moreStone.get(0)).isSameAs(stone.get(0));
    }

    // the store's map holds a section weakly, so a full collection clears it once no player holds it
    @Test
    void collectsASectionNobodyHolds() throws InterruptedException {
        GameData data = HeadlessProtocol.data(Release.V26_4);
        TestChunks chunks = new TestChunks(data);
        SectionStore store = new SectionStore(ReleaseBlocks.of(data));
        Random random = new Random(11);
        List<Section> stored = read(store, chunks, data, encoded(chunks, sections -> {
            for (ChunkSection section : sections) {
                fill(section, store, random, 40);
            }
        }));
        assertThat(store.size()).isPositive();
        WeakReference<Section> collected = new WeakReference<>(stored.get(1));
        stored = null;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (collected.get() != null && System.nanoTime() < deadline) {
            System.gc();
            Thread.sleep(10);
        }
        assertThat(collected.get()).isNull();
        read(store, chunks, data, encoded(chunks, sections -> fill(sections.get(0), store, random, 40)));
        assertThat(store.size()).isEqualTo(1);
    }

    // sections of every kind of palette: one state, a short list, a long list and none, each from random states
    static void fillRandomly(List<ChunkSection> sections, SectionStore store, Random random) {
        for (ChunkSection section : sections) {
            int distinct = switch (random.nextInt(4)) {
                case 0 -> 1;
                case 1 -> 2 + random.nextInt(15);
                case 2 -> 17 + random.nextInt(240);
                default -> 300 + random.nextInt(700);
            };
            fill(section, store, random, distinct);
        }
    }

    private static void fill(ChunkSection section, SectionStore store, Random random, int distinct) {
        List<BlockState> states = new ArrayList<>();
        for (int state = 0; state < distinct; state++) {
            states.add(store.kinds().state(random.nextInt(store.kinds().stateCount())));
        }
        // a place in eight is set, the rest left air, which still sends every kind of palette
        PalettedContainer<BlockState> blocks = section.blockStates();
        for (int place = 0; place < 512; place++) {
            int index = random.nextInt(4096);
            blocks.set(index & 15, index >> 8, index >> 4 & 15, states.get(random.nextInt(distinct)));
        }
    }

    private static void fill(ChunkSection section, TestChunks chunks) {
        BlockState stone = chunks.state(BlockType.STONE);
        for (int index = 0; index < 4096; index++) {
            section.blockStates().set(index & 15, index >> 8, index >> 4 & 15, stone);
        }
    }

    static byte[] encoded(TestChunks chunks, Consumer<List<ChunkSection>> fill) {
        LevelChunkWithLight made = ROOK_PROTOCOL.packet(Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT);
        chunks.fill(made, 0, 0, fill);
        return ROOK_PROTOCOL.codec().encode(HeadlessProtocol.data(Release.V26_4), made);
    }

    static List<Section> read(SectionStore store, TestChunks chunks, GameData data, byte[] bytes) {
        LevelChunkWithLight sent = ROOK_PROTOCOL.codec().decode(data, Play.Clientbound.LEVEL_CHUNK_WITH_LIGHT, bytes);
        List<Section> sections = new ArrayList<>();
        sent.sections(chunks.overworld(), (_, view) -> sections.add(store.section(view.blockStates())));
        return sections;
    }
}
