/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.chunk;

import ac.rook.core.world.block.ReleaseBlocks;
import ac.rook.protocol.release.GameData;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// one for all players of a release, unless the server tags other blocks climbable
public final class SectionStores {

    static final int MAX_STORES = 24; // twice the releases Rook supports

    private final Map<ReleaseBlocks, SectionStore> stores = new ConcurrentHashMap<>();

    public SectionStore of(GameData data) {
        ReleaseBlocks blocks = ReleaseBlocks.of(data);
        SectionStore stored = stores.get(blocks);
        if (stored != null) {
            return stored;
        }
        boolean full = stores.size() >= MAX_STORES;
        return full ? new SectionStore(blocks) : stores.computeIfAbsent(blocks, SectionStore::new);
    }

    int size() {
        return stores.size();
    }
}
