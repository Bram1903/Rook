/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.event.table;

import org.jspecify.annotations.Nullable;

public final class PacketRows {
    private final @Nullable PacketRow[][] rows;
    private final boolean[][] unread;

    PacketRows(@Nullable PacketRow[][] rows, boolean[][] unread) {
        this.rows = rows;
        this.unread = unread;
    }

    public @Nullable PacketRow row(int table, int id) {
        @Nullable PacketRow[] byId = rows[table];
        return id >= 0 && id < byId.length ? byId[id] : null;
    }

    public boolean shouldRead(int table, int id) {
        boolean[] byId = unread[table];
        return id < 0 || id >= byId.length || !byId[id];
    }
}
