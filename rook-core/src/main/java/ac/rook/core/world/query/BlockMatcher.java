/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.query;

import ac.rook.core.math.BlockRange;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.PendingBlocks;
import ac.rook.core.world.change.moving.MovingPistons;
import ac.rook.core.world.change.prediction.Prediction;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.core.world.chunk.Chunk;
import ac.rook.core.world.chunk.Section;
import lombok.AccessLevel;
import lombok.Getter;

import java.util.List;
import java.util.function.IntPredicate;

// BlockMatcher.anyMatched
final class BlockMatcher {

    private final PendingBlocks pending;
    private final Predictions predictions;
    private final MovingPistons pistons;
    private final BlockKinds blockKinds;
    private final BlockReads reads;
    private final IntPredicate matches = this::matches;
    private final IntPredicate typeMatches = this::typeMatches;
    private final BlockRange sectionBlocks = new BlockRange();

    @Getter(AccessLevel.PACKAGE)
    private int kinds;

    BlockMatcher(
            PendingBlocks pending,
            Predictions predictions,
            MovingPistons pistons,
            BlockKinds blockKinds,
            BlockReads reads) {
        this.pending = pending;
        this.predictions = predictions;
        this.pistons = pistons;
        this.blockKinds = blockKinds;
        this.reads = reads;
    }

    void kinds(int kinds) {
        this.kinds = kinds;
    }

    boolean releaseHasMatch() {
        return blockKinds.releaseHas(kinds);
    }

    // Level.getBlockState gives void air outside the height
    TriState anyMatched(Chunk chunk, BlockRange blocks) {
        boolean unknown = false;
        for (int sectionY = blocks.minY() >> 4; sectionY <= blocks.maxY() >> 4; sectionY++) {
            Section section = chunk.section(sectionY);
            if (section == null) {
                continue;
            }
            sectionBlocks.withinSection(blocks, sectionY);
            TriState found = mayHaveChanged(chunk, section, sectionY)
                    ? anyPossibleMatched(chunk, section, chunk.hasPending(sectionY))
                    : TriState.of(section.maybeHas(kinds) && anyMatched(section));
            if (found.isTrue()) {
                return TriState.TRUE;
            }
            unknown |= found.isUnknown();
        }
        return unknown ? TriState.UNKNOWN : TriState.FALSE;
    }

    void cache(CachedBlocks into, Chunk chunk, BlockRange blocks) {
        for (int sectionY = blocks.minY() >> 4; sectionY <= blocks.maxY() >> 4; sectionY++) {
            Section section = chunk.section(sectionY);
            if (section == null) {
                continue;
            }
            sectionBlocks.withinSection(blocks, sectionY);
            if (mayHaveChanged(chunk, section, sectionY)) {
                cachePossible(into, chunk, section);
            } else if (section.maybeHas(CachedBlocks.EVERY_KIND)) {
                cacheCertain(into, section);
            }
        }
    }

    private boolean mayHaveChanged(Chunk chunk, Section section, int sectionY) {
        return chunk.mayBeEmpty()
                || chunk.hasPending(sectionY)
                || section.hasUnknown()
                || predictions.intersects(sectionBlocks)
                || pistons.intersects(sectionBlocks);
    }

    private boolean anyMatched(Section section) {
        while (sectionBlocks.next()) {
            reads.add();
            if (matches(section.stateId(sectionBlocks.x(), sectionBlocks.y(), sectionBlocks.z()))) {
                return true;
            }
        }
        return false;
    }

    private TriState anyPossibleMatched(Chunk chunk, Section section, boolean hasPending) {
        boolean unknown = false;
        while (sectionBlocks.next()) {
            reads.add();
            TriState found =
                    matchedAt(chunk, section, hasPending, sectionBlocks.x(), sectionBlocks.y(), sectionBlocks.z());
            if (found.isTrue()) {
                return TriState.TRUE;
            }
            unknown |= found.isUnknown();
        }
        return unknown ? TriState.UNKNOWN : TriState.FALSE;
    }

    private TriState matchedAt(Chunk chunk, Section section, boolean hasPending, int x, int y, int z) {
        int stateId = section.stateId(x, y, z);
        if (pistons.covers(x, y, z)) {
            boolean mayMatch = predictions.covers(x, y, z)
                    || (pistons.pushedKinds(x, y, z) & kinds) != 0
                    || serverTypeMayMatch(chunk, hasPending, x, y, z, stateId);
            return mayMatch ? TriState.UNKNOWN : TriState.FALSE;
        }
        boolean predicted = predictions.covers(x, y, z);
        if (predicted || stateId == Section.UNKNOWN) {
            PossibleBlock sent = stateId == Section.UNKNOWN
                    ? pending.possibleBlock(chunk, x, y, z, chunk.unknownBlock(x, y, z))
                    : pending.possibleBlock(chunk, x, y, z, stateId);
            PossibleBlock block = predicted ? predictions.block(sent, Prediction.NO_SEQUENCE, x, y, z) : sent;
            if (block instanceof PossibleBlock.Unknown unknown) {
                return mayMatch(unknown) ? TriState.UNKNOWN : TriState.FALSE;
            }
        }
        return hasPending ? pending.matches(chunk, x, y, z, stateId, matches) : TriState.of(matches(stateId));
    }

    private boolean serverTypeMayMatch(Chunk chunk, boolean hasPending, int x, int y, int z, int stateId) {
        if (stateId == Section.UNKNOWN) {
            return pending.possibleBlock(chunk, x, y, z, chunk.unknownBlock(x, y, z))
                            instanceof PossibleBlock.Unknown unknown
                    && mayMatch(unknown);
        }
        return hasPending
                ? pending.matches(chunk, x, y, z, stateId, typeMatches).canBeTrue()
                : typeMatches(stateId);
    }

    private boolean mayMatch(PossibleBlock.Unknown unknown) {
        List<BlockSummary> oneOf = unknown.oneOf();
        if (oneOf == null) {
            return true;
        }
        for (int index = 0; index < oneOf.size(); index++) {
            if (oneOf.get(index).mayBe(kinds)) {
                return true;
            }
        }
        return false;
    }

    private boolean matches(int stateId) {
        return (blockKinds.kinds(stateId) & kinds) != 0;
    }

    private boolean typeMatches(int stateId) {
        return (blockKinds.kindsOfType(stateId) & kinds) != 0;
    }

    private void cacheCertain(CachedBlocks into, Section section) {
        while (sectionBlocks.next()) {
            reads.add();
            int x = sectionBlocks.x();
            int y = sectionBlocks.y();
            int z = sectionBlocks.z();
            int stateId = section.stateId(x, y, z);
            into.putCertain(x, y, z, stateId, blockKinds.kinds(stateId));
        }
    }

    private void cachePossible(CachedBlocks into, Chunk chunk, Section section) {
        while (sectionBlocks.next()) {
            reads.add();
            int x = sectionBlocks.x();
            int y = sectionBlocks.y();
            int z = sectionBlocks.z();
            into.putPossible(x, y, z, possibleKinds(chunk, x, y, z, section.stateId(x, y, z)));
        }
    }

    private int possibleKinds(Chunk chunk, int x, int y, int z, int stateId) {
        if (pistons.covers(x, y, z) || predictions.covers(x, y, z)) {
            return CachedBlocks.EVERY_KIND;
        }
        return stateId == Section.UNKNOWN ? unknownKinds(chunk, x, y, z) : pending.kinds(chunk, x, y, z, stateId);
    }

    private int unknownKinds(Chunk chunk, int x, int y, int z) {
        List<BlockSummary> oneOf = pending.isAt(chunk, x, y, z)
                ? null
                : chunk.unknownBlock(x, y, z).oneOf();
        if (oneOf == null) {
            return CachedBlocks.EVERY_KIND;
        }
        int possible = 0;
        for (int index = 0; index < oneOf.size(); index++) {
            possible |= oneOf.get(index).kinds();
        }
        return possible;
    }
}
