/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.state.TriState;
import ac.rook.core.world.WorldSession;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

// a vanilla client has void air there, one with Bobby the blocks from before
class UnloadedChunksTest {

    private static final int X = 3;
    private static final int Y = 60;
    private static final int Z = 3;

    private final WorldSession session = new WorldSession(Release.V26_4);

    @BeforeEach
    void stand() {
        session.confirmed(() -> session.groundChunk(0, 0));
        session.standAt(0.5, 64.0, 0.5);
        assertCertain(BlockType.STONE);
    }

    @Test
    void aBlockOfAnUnloadedChunkMayStillBeThere() {
        session.confirmed(() -> session.forget(0, 0));
        assertVoidAirOr(BlockType.STONE);
        assertThat(solid()).isEqualTo(TriState.UNKNOWN);
    }

    @Test
    void aBlockThatWasNotThereIsNoSolidOne() {
        session.confirmed(() -> session.block(X, Y, Z, BlockType.AIR));
        session.confirmed(() -> session.forget(0, 0));
        assertThat(solid()).isEqualTo(TriState.FALSE);
    }

    @Test
    void aBlockSentAfterwardsMayBeThere() {
        session.confirmed(() -> session.forget(0, 0));
        session.confirmed(() -> session.block(X, Y, Z, BlockType.DIRT));
        assertVoidAirOr(BlockType.DIRT);
    }

    @Test
    void theChunkSentAgainReplacesIt() {
        session.confirmed(() -> session.forget(0, 0));
        int[] pings = session.serverTick(() -> session.chunk(0, 0, _ -> {}));
        session.session().pong(pings[0]);
        assertThat(solid()).isEqualTo(TriState.UNKNOWN);
        session.session().pong(pings[1]);
        assertCertain(BlockType.AIR);
        assertThat(solid()).isEqualTo(TriState.FALSE);
    }

    @Test
    void itIsGoneOnceThePlayerIsFarAway() {
        session.confirmed(() -> session.forget(0, 0));
        session.standAt(40.5, 64.0, 0.5);
        assertCertain(BlockType.VOID_AIR);
        session.standAt(0.5, 64.0, 0.5);
        assertCertain(BlockType.VOID_AIR);
    }

    @Test
    void oneFarAwayIsGoneAtOnce() {
        session.confirmed(() -> session.groundChunk(3, 0));
        session.confirmed(() -> session.forget(3, 0));
        assertThat(session.world().block(3 << 4, Y, Z)).isEqualTo(certain(BlockType.VOID_AIR));
    }

    @Test
    void oneInThePlaceOfAnotherMayNotHaveComeYet() {
        session.confirmed(() -> session.radius(2));
        int far = 11; // ClientChunkCache.Storage.getIndex, twice the range of 5 and one more
        int[] center = session.serverTick(() -> session.center(far, 0));
        int[] chunk = session.serverTick(() -> session.groundChunk(far, 0));
        assertThat(session.world().loaded(0, 0)).isNotEqualTo(TriState.FALSE);
        session.receive(center);
        session.receive(chunk);
        assertThat(session.world().loaded(0, 0)).isEqualTo(TriState.FALSE);
    }

    @Test
    void aChunkNeverSentHasNoBlocks() {
        assertThat(session.world().block(1 << 4, Y, Z)).isEqualTo(certain(BlockType.VOID_AIR));
    }

    private TriState solid() {
        return session.world()
                .query()
                .box(X, Y, Z, X + 0.9, Y + 0.9, Z + 0.9)
                .containsAnySolid()
                .result();
    }

    private void assertCertain(BlockType type) {
        assertThat(session.world().block(X, Y, Z)).isEqualTo(certain(type));
    }

    private void assertVoidAirOr(BlockType type) {
        assertThat(session.world().block(X, Y, Z))
                .isEqualTo(new PossibleBlock.Either(state(BlockType.VOID_AIR), state(type)));
    }

    private PossibleBlock certain(BlockType type) {
        return new PossibleBlock.Certain(state(type));
    }

    private BlockState state(BlockType type) {
        return session.chunks().state(type);
    }
}
