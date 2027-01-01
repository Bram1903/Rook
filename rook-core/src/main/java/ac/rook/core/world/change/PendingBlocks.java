/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change;

import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.chunk.Chunk;
import ac.rook.core.world.chunk.Section;
import ac.rook.protocol.world.block.BlockState;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

public final class PendingBlocks {

    private final Transactions transactions;
    private final BlockKinds kinds;
    private final ObjectArrayList<PendingBlock> pending = new ObjectArrayList<>();
    private final Long2ObjectOpenHashMap<PendingBlock> newestAt = new Long2ObjectOpenHashMap<>();
    private final LongArrayFIFOQueue queuedPings = new LongArrayFIFOQueue();
    private final Runnable applyConfirmed = this::applyConfirmed;
    private ReplacedBlockListener replaced = (_, _, _, _) -> {};
    private long lastQueuedPing = -1;
    private int applied;

    public PendingBlocks(Transactions transactions, BlockKinds kinds) {
        this.transactions = transactions;
        this.kinds = kinds;
    }

    public void listen(ReplacedBlockListener listener) {
        replaced = listener;
    }

    // Level.setBlock
    public void add(Chunk chunk, int x, int y, int z, int stateId) {
        if (!chunk.inHeight(y)) {
            return;
        }
        long ping = transactions.lastTransactionSent();
        PendingBlock added = new PendingBlock(chunk, x, y, z, stateId, ping);
        added.earlier = newestAt.put(position(x, y, z), added);
        if (added.earlier != null) {
            added.earlier.later = added;
        }
        pending.add(added);
        chunk.pendingAdded(y);
        if (ping != lastQueuedPing) {
            lastQueuedPing = ping;
            queuedPings.enqueue(ping);
            transactions.queueToPostPing(applyConfirmed);
        }
    }

    public TriState matches(Chunk chunk, int x, int y, int z, int storedId, IntPredicate matches) {
        int count = 1;
        int matching = matches.test(storedId) ? 1 : 0;
        for (PendingBlock block = newestAt(x, y, z); block != null; block = block.earlier) {
            if (block.chunk == chunk && mayBeApplied(block)) {
                count++;
                matching += matches.test(block.stateId) ? 1 : 0;
            }
        }
        return matching == 0 ? TriState.FALSE : matching == count ? TriState.TRUE : TriState.UNKNOWN;
    }

    public int kinds(Chunk chunk, int x, int y, int z, int storedId) {
        int possible = kinds.kinds(storedId);
        for (PendingBlock block = newestAt(x, y, z); block != null; block = block.earlier) {
            if (block.chunk == chunk && mayBeApplied(block)) {
                possible |= kinds.kinds(block.stateId);
            }
        }
        return possible;
    }

    public PossibleBlock possibleBlock(Chunk chunk, int x, int y, int z, int storedId) {
        int second = -1;
        for (PendingBlock block = newestAt(x, y, z); block != null; block = block.earlier) {
            int stateId = block.stateId;
            if (block.chunk != chunk || !mayBeApplied(block) || stateId == storedId || stateId == second) {
                continue;
            }
            if (second >= 0) {
                return possibleBlock(
                        chunk,
                        x,
                        y,
                        z,
                        List.of(kinds.summary(kinds.state(storedId).type())));
            }
            second = stateId;
        }
        return second < 0
                ? kinds.certain(storedId)
                : new PossibleBlock.Either(kinds.state(storedId), kinds.state(second));
    }

    public PossibleBlock possibleBlock(Chunk chunk, int x, int y, int z, PossibleBlock.Unknown stored) {
        List<BlockSummary> oneOf = stored.oneOf();
        return oneOf == null || !isAt(chunk, x, y, z) ? stored : possibleBlock(chunk, x, y, z, oneOf);
    }

    private PossibleBlock possibleBlock(Chunk chunk, int x, int y, int z, List<BlockSummary> stored) {
        List<BlockSummary> oneOf = new ArrayList<>(stored);
        for (PendingBlock block = newestAt(x, y, z); block != null; block = block.earlier) {
            BlockSummary sent = kinds.summary(kinds.state(block.stateId).type());
            if (block.chunk == chunk && mayBeApplied(block) && !oneOf.contains(sent)) {
                oneOf.add(sent);
            }
        }
        return new PossibleBlock.Unknown(List.copyOf(oneOf));
    }

    public boolean isAt(Chunk chunk, int x, int y, int z) {
        for (PendingBlock block = newestAt(x, y, z); block != null; block = block.earlier) {
            if (block.chunk == chunk) {
                return true;
            }
        }
        return false;
    }

    public boolean any() {
        return applied < pending.size();
    }

    public @Nullable BlockState newest(Chunk chunk, int x, int y, int z) {
        for (PendingBlock block = newestAt(x, y, z); block != null; block = block.earlier) {
            if (block.chunk == chunk) {
                return kinds.state(block.stateId);
            }
        }
        return null;
    }

    public void newLevel() {
        pending.clear();
        applied = 0;
        newestAt.clear();
    }

    private @Nullable PendingBlock newestAt(int x, int y, int z) {
        PendingBlock newest = newestAt.isEmpty() ? null : newestAt.get(position(x, y, z));
        if (newest != null) {
            transactions.reads().add(oldest(newest).ping + 1);
        }
        return newest;
    }

    private static PendingBlock oldest(PendingBlock newest) {
        PendingBlock oldest = newest;
        while (oldest.earlier != null) {
            oldest = oldest.earlier;
        }
        return oldest;
    }

    private void remove(PendingBlock oldest) {
        if (oldest.later == null) {
            newestAt.remove(position(oldest.x, oldest.y, oldest.z));
        } else {
            oldest.later.earlier = null;
        }
    }

    // BlockPos.asLong
    public static long position(int x, int y, int z) {
        return (x & 0x3FFFFFFL) << 38 | (z & 0x3FFFFFFL) << 12 | y & 0xFFFL;
    }

    private boolean mayBeApplied(PendingBlock block) {
        return transactions.receivedTick(block.ping) != Transactions.NOT_RECEIVED;
    }

    private void applyConfirmed() {
        long ping = queuedPings.dequeueLong();
        while (applied < pending.size() && pending.get(applied).ping <= ping) {
            PendingBlock block = pending.get(applied++);
            Section section = block.chunk.section(block.y >> 4);
            if (section != null) {
                replaced.blockReplaced(block.x, block.y, block.z, section.stateId(block.x, block.y, block.z));
            }
            block.chunk.setBlock(block.x, block.y, block.z, block.stateId, kinds);
            block.chunk.pendingRemoved(block.y);
            remove(block);
        }
        if (applied * 2 >= pending.size()) {
            pending.removeElements(0, applied);
            applied = 0;
        }
    }

    @RequiredArgsConstructor
    private static final class PendingBlock {

        private final Chunk chunk;
        private final int x;
        private final int y;
        private final int z;
        private final int stateId;
        private final long ping;
        private @Nullable PendingBlock earlier;
        private @Nullable PendingBlock later;
    }
}
