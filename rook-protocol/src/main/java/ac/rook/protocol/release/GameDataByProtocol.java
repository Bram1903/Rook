/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.release;

import ac.rook.protocol.log.LimitedLogger;

import java.util.concurrent.atomic.AtomicReferenceArray;

public final class GameDataByProtocol {
    private final Protocols protocols;
    private final LimitedLogger unreadable;
    private final AtomicReferenceArray<GameData> byNumber;
    private final SyncedGameDataCache synced;

    public GameDataByProtocol(Protocols protocols, LimitedLogger unreadable) {
        this.protocols = protocols;
        this.unreadable = unreadable;
        this.byNumber = new AtomicReferenceArray<>(maxNumber() + 1);
        this.synced = new SyncedGameDataCache(protocols);
    }

    public GameData of(Protocol protocol) {
        if (!protocol.supported()) {
            throw new IllegalArgumentException("No game data for unknown protocol " + protocol.number());
        }
        GameData data = byNumber.get(protocol.number());
        return data != null ? data : create(protocol);
    }

    public SyncedGameDataCache synced() {
        return synced;
    }

    private synchronized GameData create(Protocol protocol) {
        GameData data = byNumber.get(protocol.number());
        if (data == null) {
            data = protocols.gameData(protocol, unreadable);
            byNumber.set(protocol.number(), data);
        }
        return data;
    }

    private static int maxNumber() {
        int max = 0;
        for (Release release : Release.all()) {
            max = Math.max(max, release.protocol().number());
        }
        return max;
    }
}
