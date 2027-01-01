/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper.user;

import ac.rook.protocol.connection.ConnectionUser;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

final class LoggedInUser {
    private final ConnectionUser user;
    private volatile @Nullable Player player;
    private volatile boolean ready;

    LoggedInUser(ConnectionUser user) {
        this.user = user;
    }

    ConnectionUser user() {
        return user;
    }

    @Nullable
    Player player() {
        return player;
    }

    boolean ready() {
        return ready;
    }

    void ready(boolean ready) {
        this.ready = ready;
    }

    // the player is set before the user's thread makes it available, which reads it there
    void bind(Player bound) {
        player = bound;
    }
}
