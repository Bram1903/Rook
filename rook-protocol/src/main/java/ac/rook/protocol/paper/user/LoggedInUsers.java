/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.paper.user;

import ac.rook.protocol.connection.ConnectionUser;
import ac.rook.protocol.user.ProtocolUser;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

// by their unique id, and never by a channel, which ProtocolLib replaces on a server
final class LoggedInUsers {
    private final ConcurrentMap<UUID, List<LoggedInUser>> users = new ConcurrentHashMap<>();
    private final ConcurrentMap<UUID, Unbound> unbound = new ConcurrentHashMap<>();
    private final ConcurrentMap<ConnectionUser, Long> connecting = new ConcurrentHashMap<>();
    private final AtomicLong connected = new AtomicLong();

    void connecting(ConnectionUser user) {
        connecting.put(user, connected.incrementAndGet());
    }

    // a player joins after its own connection has started, so a later one is not its login
    boolean mayStillLogIn(UUID uniqueId) {
        Unbound waiting = unbound.get(uniqueId);
        return waiting != null && connecting.values().stream().anyMatch(number -> number <= waiting.connected());
    }

    // a second login of one unique id waits behind the first, which the server disconnects before it lets it in
    void login(UUID uniqueId, ConnectionUser user) {
        connecting.remove(user);
        users.compute(uniqueId, (_, logins) -> {
            List<LoggedInUser> next = logins == null ? new ArrayList<>() : new ArrayList<>(logins);
            if (find(next, user) == null) {
                next.add(new LoggedInUser(user));
            }
            return List.copyOf(next);
        });
    }

    // another connection of the same account can stay in the configuration, so the last to join stands first
    void joined(UUID uniqueId, LoggedInUser user) {
        users.computeIfPresent(uniqueId, (_, logins) -> {
            List<LoggedInUser> next = new ArrayList<>(logins);
            if (next.remove(user)) {
                next.addFirst(user);
            }
            return List.copyOf(next);
        });
        user.ready(true);
    }

    void ended(ConnectionUser user) {
        connecting.remove(user);
    }

    void unbound(UUID uniqueId, Player player) {
        unbound.put(uniqueId, new Unbound(player, connected.get()));
    }

    @SuppressWarnings("ReferenceEquality")
    boolean waiting(UUID uniqueId, Player player) {
        Unbound waiting = unbound.get(uniqueId);
        return waiting != null && waiting.player() == player;
    }

    @SuppressWarnings("ReferenceEquality")
    boolean removeUnbound(UUID uniqueId, Player player) {
        Unbound waiting = unbound.get(uniqueId);
        return waiting != null && waiting.player() == player && unbound.remove(uniqueId, waiting);
    }

    @Nullable
    Player removeUnbound(UUID uniqueId) {
        Unbound removed = unbound.remove(uniqueId);
        return removed == null ? null : removed.player();
    }

    void remove(UUID uniqueId, Predicate<LoggedInUser> filter) {
        users.computeIfPresent(uniqueId, (_, logins) -> {
            List<LoggedInUser> next = new ArrayList<>(logins);
            next.removeIf(filter);
            return next.isEmpty() ? null : List.copyOf(next);
        });
    }

    @Nullable
    LoggedInUser current(UUID uniqueId) {
        List<LoggedInUser> logins = users.get(uniqueId);
        return logins == null ? null : logins.getFirst();
    }

    @Nullable
    LoggedInUser user(UUID uniqueId, ProtocolUser user) {
        List<LoggedInUser> logins = users.get(uniqueId);
        return logins == null ? null : find(logins, user);
    }

    @SuppressWarnings("ReferenceEquality")
    private static @Nullable LoggedInUser find(List<LoggedInUser> logins, ProtocolUser user) {
        for (LoggedInUser login : logins) {
            if (login.user() == user) {
                return login;
            }
        }
        return null;
    }

    // connected is how many connections had started as the player joined
    private record Unbound(Player player, long connected) {}
}
