/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.connection.state.registry;

import ac.rook.protocol.packet.table.PacketCodecTable;
import ac.rook.protocol.registry.packed.PackedRegistry;
import ac.rook.protocol.registry.packed.PackedTags;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.release.GameDataByProtocol;
import ac.rook.protocol.release.ProtocolInUse;
import ac.rook.protocol.release.SyncedGameDataCache;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// synced registries apply when the configuration finishes, all at once as in vanilla's client
public final class SyncedRegistries {
    private final PacketCodecTable codecs;
    private final SyncedGameDataCache cache;
    private @Nullable List<PackedRegistry> registries;
    private @Nullable List<PackedTags> tags;
    private GameData data;

    public SyncedRegistries(ProtocolInUse protocol, GameDataByProtocol gameData) {
        this.codecs = protocol.codecs().table();
        this.cache = gameData.synced();
        this.data = gameData.of(protocol.codecs().ids().protocol());
    }

    public void add(PackedRegistry registry) {
        List<PackedRegistry> pending = registries;
        if (pending == null) {
            pending = new ArrayList<>();
            registries = pending;
        }
        pending.add(registry);
    }

    public void addTags(List<PackedTags> synced) {
        List<PackedTags> pending = tags;
        if (pending == null) {
            pending = new ArrayList<>();
            tags = pending;
        }
        pending.addAll(synced);
    }

    public @Nullable GameData apply() {
        List<PackedRegistry> syncedRegistries = registries;
        List<PackedTags> syncedTags = tags;
        if (syncedRegistries == null && syncedTags == null) {
            return null;
        }
        SyncedGameDataCache.SyncedGameData syncedGameData = cache.get(
                data,
                syncedRegistries == null ? List.of() : syncedRegistries,
                syncedTags == null ? List.of() : syncedTags);
        registries = null;
        tags = null;
        codecs.switchTo(syncedGameData.codecs());
        data = syncedGameData.data();
        return syncedGameData.data();
    }
}
