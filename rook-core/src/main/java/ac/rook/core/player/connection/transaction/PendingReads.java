/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.connection.transaction;

import lombok.Getter;

@Getter
public final class PendingReads {

    public static final long NONE = Long.MAX_VALUE;

    private long oldest = NONE;

    public void start() {
        oldest = NONE;
    }

    public void add(long ping) {
        oldest = Math.min(oldest, ping);
    }
}
