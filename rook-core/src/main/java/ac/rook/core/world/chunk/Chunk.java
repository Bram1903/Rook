/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.player.connection.transaction.PendingReads;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.PossibleBlock;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

public final class Chunk {

    @Getter
    private final int x;

    @Getter
    private final int z;

    private final int minSection;
    private final Section[] sections;
    private int @Nullable [] pending;
    private boolean[] rain;
    private @Nullable Int2ObjectMap<PossibleBlock.Unknown> unknown;

    @Getter
    private boolean confirmed;

    @Getter
    private @Nullable Chunk replaced;

    @Getter
    private long pingBefore;

    @Getter
    private boolean unloading;

    // whether the client may have its empty chunk in place of this one: it arrives, or was unloaded
    @Getter
    private boolean mayBeEmpty;

    @Getter
    private long changePing;

    public Chunk(int x, int z, int minSection, Section[] sections, boolean[] rain) {
        this.x = x;
        this.z = z;
        this.minSection = minSection;
        this.sections = sections;
        this.rain = rain;
    }

    public boolean isAt(int x, int z) {
        return this.x == x && this.z == z;
    }

    public @Nullable Section section(int sectionY) {
        int index = sectionY - minSection;
        return index >= 0 && index < sections.length ? sections[index] : null;
    }

    // ChunkAccess.getNoiseBiome
    public boolean mayRain(int minSectionY, int maxSectionY) {
        int max = Math.clamp(maxSectionY - minSection, 0, rain.length - 1);
        for (int index = Math.clamp(minSectionY - minSection, 0, rain.length - 1); index <= max; index++) {
            if (rain[index]) {
                return true;
            }
        }
        return replaced != null && replaced.mayRain(minSectionY, maxSectionY);
    }

    public void addRain(boolean[] added) {
        for (int index = 0; index < rain.length; index++) {
            rain[index] |= added[index];
        }
    }

    public void replaceRain(boolean[] rain) {
        this.rain = rain;
    }

    public boolean hasPending(int sectionY) {
        int index = sectionY - minSection;
        return index >= 0 && index < sections.length && pendingIn(index) > 0;
    }

    public TriState loaded() {
        boolean loaded = confirmed || replaced != null && replaced.loaded().isTrue();
        return loaded && !unloading ? TriState.TRUE : TriState.UNKNOWN;
    }

    // LevelChunk.replaceWithPacketData, the client is never without the chunk
    public void replace(Chunk replaced, long pingBefore) {
        this.replaced = replaced;
        this.pingBefore = pingBefore;
    }

    public void arrives(long ping) {
        mayBeEmpty = true;
        changePing = ping;
    }

    public void confirm() {
        confirmed = true;
        mayBeEmpty = false;
        replaced = null;
    }

    // equal sections are shared, and one a player changed is a copy
    public boolean sameBlocks(Chunk other) {
        for (int index = 0; index < sections.length; index++) {
            if (sections[index] != other.sections[index] || other.pendingIn(index) > 0) {
                return false;
            }
        }
        return true;
    }

    public void unload(long ping) {
        unloading = true;
        mayBeEmpty = false;
        changePing = ping;
    }

    public void unloaded() {
        mayBeEmpty = true;
        changePing = PendingReads.NONE;
    }

    private int pendingIn(int index) {
        return pending == null ? 0 : pending[index];
    }

    public void pendingAdded(int y) {
        addPending(y, 1);
    }

    public void pendingRemoved(int y) {
        addPending(y, -1);
    }

    private void addPending(int y, int added) {
        if (pending == null) {
            pending = new int[sections.length];
        }
        pending[(y >> 4) - minSection] += added;
    }

    public void setBlock(int x, int y, int z, int stateId, BlockKinds kinds) {
        int index = (y >> 4) - minSection;
        if (index < 0 || index >= sections.length) {
            return;
        }
        if (sections[index].shared()) {
            sections[index] = sections[index].copy();
        }
        sections[index].set(x, y, z, stateId, kinds);
        if (unknown != null) {
            unknown.remove(index(x, y, z));
        }
    }

    public void setUnknown(int x, int y, int z, PossibleBlock.Unknown block, BlockKinds kinds) {
        setBlock(x, y, z, Section.UNKNOWN, kinds);
        if (unknown == null) {
            unknown = new Int2ObjectOpenHashMap<>();
        }
        unknown.put(index(x, y, z), block);
    }

    public PossibleBlock.Unknown unknownBlock(int x, int y, int z) {
        return unknown == null ? PossibleBlock.ANY : unknown.getOrDefault(index(x, y, z), PossibleBlock.ANY);
    }

    // Level.isOutsideBuildHeight
    public boolean inHeight(int y) {
        int index = (y >> 4) - minSection;
        return index >= 0 && index < sections.length;
    }

    private static int index(int x, int y, int z) {
        return y << 8 | (z & 15) << 4 | x & 15;
    }
}
