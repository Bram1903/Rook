/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction.id;

// safe on any thread
public interface PingIdSource {

    static PingIdSource standard() {
        return () -> PingIds.STANDARD;
    }

    default boolean yields() {
        return true;
    }

    // whether Rook pings around a single packet. A recording has those pings, as every plugin sees them
    default boolean bundles() {
        return true;
    }

    PingIds current();
}
