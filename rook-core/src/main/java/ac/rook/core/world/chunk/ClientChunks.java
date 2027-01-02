/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.player.connection.transaction.PendingReads;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.state.SplitState;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.position.ChunkPosition;
import org.jspecify.annotations.Nullable;

// ClientChunkCache.Storage
public final class ClientChunks {

    public static final int DEFAULT_RADIUS = 3; // ClientPacketListener.serverChunkRadius

    private final Transactions transactions;
    private final SplitState<ChunkPosition> viewCenter;
    private final SplitState<Integer> chunkRadius;
    private final UnloadedChunks unloaded;
    private int radius;
    private int viewRange;
    private Chunk[] chunks;
    private int viewCenterX;
    private int viewCenterZ;
    private int level;
    private boolean levelPending;
    private long levelPing;

    public ClientChunks(Transactions transactions, Positions positions) {
        int storageRange = calculateStorageRange(DEFAULT_RADIUS);

        this.transactions = transactions;
        this.viewCenter = transactions.splitState(new ChunkPosition(0, 0));
        this.chunkRadius = transactions.splitState(storageRange);
        this.unloaded = new UnloadedChunks(positions);
        this.radius = storageRange;
        this.viewRange = radius * 2 + 1;
        this.chunks = new Chunk[viewRange * viewRange];
    }

    // ClientLevel makes a new ClientChunkCache
    public void newLevel(int serverChunkRadius) {
        viewCenterX = 0;
        viewCenterZ = 0;
        radius = calculateStorageRange(serverChunkRadius);
        viewRange = radius * 2 + 1;
        chunks = new Chunk[viewRange * viewRange];
        viewCenter.set(new ChunkPosition(0, 0));
        chunkRadius.set(radius);
        unloaded.clear();
        int newLevel = ++level;
        levelPending = true;
        levelPing = transactions.lastTransactionSent() + 1;
        transactions.queueToPostPing(() -> {
            if (level == newLevel) {
                levelPending = false;
            }
        });
    }

    public void updateViewCenter(int x, int z) {
        viewCenterX = x;
        viewCenterZ = z;
        viewCenter.set(new ChunkPosition(x, z));
    }

    // ClientChunkCache.updateViewRadius
    public void updateViewRadius(int viewDistance) {
        int newRadius = calculateStorageRange(viewDistance);
        if (newRadius == radius) {
            return;
        }
        Chunk[] previous = chunks;
        radius = newRadius;
        viewRange = radius * 2 + 1;
        chunks = new Chunk[viewRange * viewRange];
        for (Chunk chunk : previous) {
            if (chunk != null && inRange(chunk.x(), chunk.z())) {
                chunks[index(chunk.x(), chunk.z())] = chunk;
            }
        }
        chunkRadius.set(radius);
    }

    // ClientChunkCache.replaceWithPacketData
    public void replace(Chunk chunk) {
        Chunk previous = chunks[index(chunk.x(), chunk.z())];
        Chunk replaced = chunk(chunk.x(), chunk.z());
        if (replaced != null) {
            chunk.replace(replaced, transactions.lastTransactionSent());
        } else if (previous == null || !previous.isAt(chunk.x(), chunk.z())) {
            chunk.arrives(transactions.lastTransactionSent() + 1);
        } else if (previous.mayBeEmpty()) {
            chunk.replace(previous, transactions.lastTransactionSent());
            chunk.arrives(transactions.lastTransactionSent() + 1);
            unloaded.remove(previous);
        }
        chunks[index(chunk.x(), chunk.z())] = chunk;
        transactions.queueToPostPing(chunk::confirm);
    }

    // ClientChunkCache.drop
    public void drop(int x, int z) {
        Chunk chunk = chunk(x, z);
        if (chunk == null) {
            return;
        }
        chunk.unload(transactions.lastTransactionSent() + 1);
        transactions.queueToPostPing(() -> {
            if (chunks[index(chunk.x(), chunk.z())] != chunk) {
                return;
            }
            if (unloaded.add(chunk)) {
                chunk.unloaded();
            } else {
                chunks[index(chunk.x(), chunk.z())] = null;
            }
        });
    }

    public void tickEnd() {
        for (Chunk far = unloaded.removeFar(); far != null; far = unloaded.removeFar()) {
            if (chunks[index(far.x(), far.z())] == far) {
                chunks[index(far.x(), far.z())] = null;
            }
        }
    }

    public @Nullable Chunk chunk(int x, int z) {
        if (!inRange(x, z)) {
            return null;
        }
        Chunk chunk = chunks[index(x, z)];
        return chunk != null && chunk.isAt(x, z) && !chunk.unloading() ? chunk : null;
    }

    // the server sends the blocks a player clicked on also for a chunk it took away
    public @Nullable Chunk updated(int x, int z) {
        Chunk chunk = chunks[index(x, z)];
        boolean unloaded = chunk != null && chunk.isAt(x, z) && chunk.unloading() && this.unloaded.isNear(chunk);
        return unloaded ? chunk : chunk(x, z);
    }

    public @Nullable Chunk readable(int x, int z) {
        Chunk chunk = chunks[index(x, z)];
        if (chunk == null
                || !chunk.isAt(x, z)
                || levelPending
                || !chunk.loaded().isTrue()) {
            return null;
        }
        return inPossibleRange(x, z).isTrue() ? certain(chunk) : null;
    }

    // one that is there or ClientChunkCache's empty chunk, or the one it replaces
    public @Nullable Chunk possible(int x, int z) {
        Chunk chunk = chunks[index(x, z)];
        return chunk != null && chunk.isAt(x, z) && chunk.mayBeEmpty() && !levelPending ? chunk : null;
    }

    private @Nullable Chunk certain(Chunk chunk) {
        if (chunk.replaced() == null) {
            return chunk;
        }
        Chunk replaced = certain(chunk.replaced());
        if (!mayHaveArrived(chunk)) {
            return replaced;
        }
        return replaced != null && chunk.sameBlocks(replaced) ? chunk : null;
    }

    private boolean mayHaveArrived(Chunk chunk) {
        return transactions.receivedTick(chunk.pingBefore()) != Transactions.NOT_RECEIVED;
    }

    // ClientChunkCache.getChunk
    public TriState loaded(int x, int z) {
        TriState loaded = mayBeLoaded(x, z);
        if (loaded.isUnknown()) {
            Chunk chunk = chunks[index(x, z)];
            boolean changes =
                    chunk != null && chunk.isAt(x, z) && !chunk.loaded().isTrue();
            transactions.reads().add(levelPending ? levelPing : changes ? chunk.changePing() : PendingReads.NONE);
        }
        return loaded;
    }

    public boolean mayNotHaveLoaded(int x, int z) {
        Chunk chunk = chunks[index(x, z)];
        if (levelPending || chunk == null || !chunk.isAt(x, z)) {
            return true;
        }
        return !chunk.unloading() && chunk.replaced() == null && !chunk.loaded().isTrue();
    }

    private TriState mayBeLoaded(int x, int z) {
        Chunk chunk = chunks[index(x, z)];
        TriState inRange = inPossibleRange(x, z);
        if (chunk == null || !chunk.isAt(x, z)) {
            // until the client has the chunk in its place, it may have the one that was there before
            boolean mayBeThere = levelPending || inRange.isUnknown() || chunk != null && !chunk.confirmed();
            return mayBeThere ? TriState.UNKNOWN : TriState.FALSE;
        }
        return levelPending ? TriState.UNKNOWN : chunk.loaded().and(inRange);
    }

    // Storage.inRange
    public boolean inRange(int x, int z) {
        return Math.abs(x - viewCenterX) <= radius && Math.abs(z - viewCenterZ) <= radius;
    }

    private TriState inPossibleRange(int x, int z) {
        int inside = 0;
        int count = 0;
        for (int index = 0; index < viewCenter.possibleCount(); index++) {
            ChunkPosition center = viewCenter.possible(index);
            for (int each = 0; each < chunkRadius.possibleCount(); each++) {
                int range = chunkRadius.possible(each);
                count++;
                if (Math.abs(x - center.x()) <= range && Math.abs(z - center.z()) <= range) {
                    inside++;
                }
            }
        }
        return inside == 0 ? TriState.FALSE : inside == count ? TriState.TRUE : TriState.UNKNOWN;
    }

    // Storage.getIndex
    private int index(int x, int z) {
        return Math.floorMod(z, viewRange) * viewRange + Math.floorMod(x, viewRange);
    }

    // ClientChunkCache.calculateStorageRange
    private static int calculateStorageRange(int viewDistance) {
        return Math.max(2, viewDistance) + 3;
    }
}
