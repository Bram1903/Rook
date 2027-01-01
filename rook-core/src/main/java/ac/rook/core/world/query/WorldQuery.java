/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.query;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.change.PendingBlocks;
import ac.rook.core.world.change.moving.MovingPistons;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.core.world.chunk.Chunk;
import ac.rook.core.world.chunk.ClientChunks;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;

// one a player, reused by every query
public final class WorldQuery {

    private static final double MAX_BLOCKS = 32_768.0; // more than BlockArea, as most sections are not read at all

    private final ClientChunks chunks;
    private final BlockMatcher matcher;
    private final CachedBlocks cached;
    private final MutableBox box = MutableBox.empty();
    private final BlockRange blocks = new BlockRange();
    private final BlockRange chunkBlocks = new BlockRange();
    private boolean findsUnloaded;

    public WorldQuery(
            ClientChunks chunks,
            PendingBlocks pending,
            Predictions predictions,
            MovingPistons pistons,
            BlockKinds kinds,
            CachedBlocks cached,
            BlockReads reads) {
        this.chunks = chunks;
        this.matcher = new BlockMatcher(pending, predictions, pistons, kinds, reads);
        this.cached = cached;
    }

    public WorldQuery box(AxisAlignedBox of) {
        box.set(of);
        return this;
    }

    public WorldQuery box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        box.set(minX, minY, minZ, maxX, maxY, maxZ);
        return this;
    }

    public WorldQuery expand(double amount) {
        return expand(amount, amount, amount);
    }

    public WorldQuery expand(double x, double y, double z) {
        box.inflate(x, y, z);
        return this;
    }

    public WorldQuery move(double x, double y, double z) {
        box.move(x, y, z);
        return this;
    }

    public WorldQuery containsAny(BlockKind kind) {
        return containsAny(kind.bit());
    }

    public WorldQuery containsAny(BlockKind kind, BlockKind other) {
        return containsAny(kind.bit() | other.bit());
    }

    private WorldQuery containsAny(int kinds) {
        matcher.kinds(kinds);
        findsUnloaded = false;
        return this;
    }

    public WorldQuery containsAnySolid() {
        return containsAny(BlockKind.COLLIDER);
    }

    public WorldQuery containsAnyFluid() {
        return containsAny(BlockKind.FLUID);
    }

    public boolean cache() {
        cached.clear();
        if (BlockArea.tooLarge(box) || !cached.start(blocks.set(box))) {
            return false;
        }
        for (int chunkX = blocks.minX() >> 4; chunkX <= blocks.maxX() >> 4; chunkX++) {
            for (int chunkZ = blocks.minZ() >> 4; chunkZ <= blocks.maxZ() >> 4; chunkZ++) {
                cache(chunkX, chunkZ);
            }
        }
        return true;
    }

    public void clearCache() {
        cached.clear();
    }

    public WorldQuery containsUnloadedBlock() {
        findsUnloaded = true;
        return this;
    }

    // BlockGetter.getBlockStates
    public TriState result() {
        if (!findsUnloaded && !matcher.releaseHasMatch()) {
            return TriState.FALSE;
        }
        blocks.set(box);
        if (!findsUnloaded && cached.covers(blocks)) {
            TriState found = cached.containsAny(matcher.kinds(), blocks);
            if (!found.isUnknown()) {
                return found;
            }
        }
        if (BlockArea.blocks(box) > MAX_BLOCKS || BlockArea.tooManyChunks(box)) {
            return TriState.UNKNOWN;
        }
        boolean unknown = false;
        for (int chunkX = blocks.minX() >> 4; chunkX <= blocks.maxX() >> 4; chunkX++) {
            for (int chunkZ = blocks.minZ() >> 4; chunkZ <= blocks.maxZ() >> 4; chunkZ++) {
                TriState found = findsUnloaded ? chunks.loaded(chunkX, chunkZ).not() : anyMatched(chunkX, chunkZ);
                if (found.isTrue()) {
                    return TriState.TRUE;
                }
                unknown |= found.isUnknown();
            }
        }
        return unknown ? TriState.UNKNOWN : TriState.FALSE;
    }

    private void cache(int chunkX, int chunkZ) {
        chunkBlocks.withinChunk(blocks, chunkX, chunkZ);
        Chunk readable = chunks.readable(chunkX, chunkZ);
        Chunk chunk = readable != null ? readable : chunks.possible(chunkX, chunkZ);
        boolean replaces = readable == null && chunk != null && chunk.replaced() != null;
        if (chunk != null && !replaces) {
            matcher.cache(cached, chunk, chunkBlocks);
        } else if (chunks.loaded(chunkX, chunkZ).canBeTrue()) {
            while (chunkBlocks.next()) {
                cached.putPossible(chunkBlocks.x(), chunkBlocks.y(), chunkBlocks.z(), CachedBlocks.EVERY_KIND);
            }
        }
    }

    private TriState anyMatched(int chunkX, int chunkZ) {
        Chunk chunk = chunks.readable(chunkX, chunkZ);
        Chunk possible = chunk == null ? chunks.possible(chunkX, chunkZ) : null;
        if (possible != null) {
            TriState found = anyPossibleMatched(possible, chunkX, chunkZ);
            return found.isFalse() ? found : found.and(chunks.loaded(chunkX, chunkZ));
        }
        if (chunk == null) {
            // ClientChunkCache.getChunk, its empty chunk
            return chunks.loaded(chunkX, chunkZ).isFalse() ? TriState.FALSE : TriState.UNKNOWN;
        }
        return matcher.anyMatched(chunk, chunkBlocks.withinChunk(blocks, chunkX, chunkZ));
    }

    private TriState anyPossibleMatched(Chunk chunk, int chunkX, int chunkZ) {
        TriState found = matcher.anyMatched(chunk, chunkBlocks.withinChunk(blocks, chunkX, chunkZ));
        return found.isTrue() || chunk.replaced() == null
                ? found
                : found.or(matcher.anyMatched(chunk.replaced(), chunkBlocks.withinChunk(blocks, chunkX, chunkZ)));
    }
}
