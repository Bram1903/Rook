/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper.user;

import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.user.ProtocolUser;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

public final class PlayerBinding {
    private final LoggedInUsers users = new LoggedInUsers();

    public void listen(ListenerRegistry listeners) {
        listeners.listen(UserEvent.CONNECT, (user, _) -> users.connecting((ConnectionUser) user));
        listeners.listen(UserEvent.LOGIN, (user, _) -> users.login(user.uniqueId(), (ConnectionUser) user));
        listeners.listen(UserEvent.CONFIGURATION, (user, _) -> userInConfiguration(user));
        listeners.listen(UserEvent.JOIN, (user, _) -> userReady(user));
        listeners.listen(UserEvent.DISCONNECT, (user, _) -> ended((ConnectionUser) user));
    }

    // one sent back to the configuration has no player until it joins again
    private void userInConfiguration(ProtocolUser connection) {
        LoggedInUser user = users.user(connection.uniqueId(), connection);
        if (user != null) {
            user.ready(false);
        }
    }

    // each side writes its own state before it reads the other's, so whichever comes second binds, exactly once
    private void userReady(ProtocolUser connection) {
        UUID uniqueId = connection.uniqueId();
        LoggedInUser user = users.user(uniqueId, connection);
        if (user == null) {
            return;
        }
        users.joined(uniqueId, user);
        Player waiting = users.removeUnbound(uniqueId);
        if (waiting != null) {
            bind(user, waiting);
        }
    }

    boolean playerReady(Player player) {
        UUID uniqueId = player.getUniqueId();
        LoggedInUser user = users.current(uniqueId);
        if (user != null && user.ready()) {
            bind(user, player);
            return true;
        }
        users.unbound(uniqueId, player);
        LoggedInUser late = users.current(uniqueId);
        if (late != null && late.ready() && users.removeUnbound(uniqueId, player)) {
            bind(late, player);
            return true;
        }
        return false;
    }

    boolean bound(Player player) {
        LoggedInUser user = users.current(player.getUniqueId());
        return user != null && user.player() != null;
    }

    boolean withoutUser(Player player) {
        UUID uniqueId = player.getUniqueId();
        return users.current(uniqueId) == null
                && !users.mayStillLogIn(uniqueId)
                && users.removeUnbound(uniqueId, player);
    }

    boolean waiting(Player player) {
        return users.waiting(player.getUniqueId(), player);
    }

    boolean quitWithoutUser(Player player) {
        UUID uniqueId = player.getUniqueId();
        return users.removeUnbound(uniqueId, player) && users.current(uniqueId) == null;
    }

    private void ended(ConnectionUser user) {
        users.ended(user);
        if (user.loggedIn()) {
            users.remove(user.uniqueId(), login -> login.user() == user);
        }
    }

    public @Nullable ProtocolUser user(Player player) {
        LoggedInUser user = users.current(player.getUniqueId());
        return user == null ? null : user.user();
    }

    public @Nullable Player player(ProtocolUser user) {
        if (!user.loggedIn()) {
            return null;
        }
        LoggedInUser found = users.user(user.uniqueId(), user);
        return found == null ? null : found.player();
    }

    // a server makes a new player for a user it sent back to the configuration, which joins once more
    @SuppressWarnings("ReferenceEquality")
    private static void bind(LoggedInUser user, Player player) {
        if (user.player() != player) {
            user.bind(player);
            user.user().execute(user.user().connection()::playerAvailable);
        }
    }
}
