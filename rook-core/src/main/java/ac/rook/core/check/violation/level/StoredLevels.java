/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.violation.level;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.user.attachment.Attachment;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class StoredLevels {

    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final ConfigHolder config;

    public StoredLevels(ConfigHolder config) {
        this.config = config;
    }

    public void track(RookProtocol rookProtocol, Attachment<RookPlayer> players) {
        rookProtocol.events().listen(players, UserEvent.JOIN, (player, context) -> join(player, context.nanos()));
        rookProtocol
                .events()
                .listen(players, UserEvent.DISCONNECT, (player, context) -> leave(player, context.nanos()));
    }

    private void join(RookPlayer player, long nanos) {
        Session session = sessions.remove(player.user().uniqueId());
        if (session != null && !expired(session, nanos)) {
            player.violations().restore(session.levels(), nanos);
        }
    }

    private boolean expired(Session session, long nanos) {
        return nanos - session.endNanos() >= config.current().violations().rejoinNanos();
    }

    private void leave(RookPlayer player, long nanos) {
        List<StoredLevel> levels = player.violations().stored(nanos);
        if (levels.isEmpty()) {
            sessions.remove(player.user().uniqueId());
        } else {
            sessions.put(player.user().uniqueId(), new Session(levels, nanos));
        }
        sessions.values().removeIf(session -> expired(session, nanos));
    }

    public void clear(UUID player) {
        sessions.remove(player);
    }

    private record Session(List<StoredLevel> levels, long endNanos) {}
}
