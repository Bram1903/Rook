/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.release;

import ac.rook.protocol.packet.table.PacketCodecTable;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedTags;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// a server syncs the same registries to every player, so the game data built from them is cached by their content
public final class SyncedGameDataCache {
    private static final int CACHE_SIZE = 16; // more than there are protocols

    private final Protocols protocols;
    private final Map<Key, SyncedGameData> entries = new LinkedHashMap<>(CACHE_SIZE * 2, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, SyncedGameData> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    public SyncedGameDataCache(Protocols protocols) {
        this.protocols = protocols;
    }

    public synchronized SyncedGameData get(GameData base, List<PackedRegistry> registries, List<PackedTags> tags) {
        Key key = new Key(base, List.copyOf(registries), List.copyOf(tags));
        SyncedGameData found = entries.get(key);
        if (found != null) {
            return found;
        }
        GameData data = protocols.withSyncedRegistries(base, key.registries(), key.tags());
        SyncedGameData built = new SyncedGameData(data, protocols.codecs(data).table());
        entries.put(key, built);
        return built;
    }

    public record SyncedGameData(GameData data, PacketCodecTable codecs) {}

    // the lists are compared whole, which is quick for registries that are the same objects. Their hash would walk
    // every entry of every registry for each join
    private record Key(GameData base, List<PackedRegistry> registries, List<PackedTags> tags) {

        @Override
        public int hashCode() {
            int hash = 31 * registries.size() + tags.size();
            for (PackedRegistry registry : registries) {
                hash = 31 * hash
                        + registry.registry().hashCode()
                        + registry.entries().size();
            }
            return hash;
        }
    }
}
