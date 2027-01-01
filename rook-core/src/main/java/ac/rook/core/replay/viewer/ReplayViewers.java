/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.replay.viewer.hud.ServerHud;
import ac.rook.core.replay.viewer.listener.ServerHudListener;
import ac.rook.core.replay.viewer.listener.ViewerListeners;
import ac.rook.core.replay.viewer.stage.ViewerConnection;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.event.Registration;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import ac.rook.protocol.user.pipeline.Position;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class ReplayViewers {

    private final RookProtocol rookProtocol;
    private final Attachment<ServerHud> serverHuds;
    private final ViewerListeners listeners;
    private final Map<ProtocolUser, ReplayViewer> viewers = new ConcurrentHashMap<>();
    private @Nullable Registration listening;

    public ReplayViewers(RookProtocol rookProtocol) {
        this.rookProtocol = rookProtocol;
        this.serverHuds = rookProtocol.attach(_ -> new ServerHud(rookProtocol));
        this.listeners = new ViewerListeners(user -> of(user).map(ReplayViewer::stages));

        rookProtocol.events(Position.CLIENT).register(new ServerHudListener(serverHuds)::register);
        // a player is marked as disconnected ahead of this, so whoever enters after it sees that
        rookProtocol.events().listen(UserEvent.DISCONNECT, (user, _) -> of(user).ifPresent(ReplayViewer::abandon));
    }

    public ReplayViewer enter(RookPlayer player, ReplayRequest request) {
        ReplayViewer viewer =
                new ReplayViewer(new ViewerConnection(rookProtocol, player, serverHuds), request, this::remove);
        add(viewer);
        viewer.enter();
        return viewer;
    }

    public Optional<ReplayViewer> of(ProtocolUser user) {
        return Optional.ofNullable(viewers.get(user));
    }

    public void stop() {
        viewers.values().forEach(ReplayViewer::abandon);
    }

    private synchronized void add(ReplayViewer viewer) {
        viewers.put(viewer.user(), viewer);
        if (listening == null) {
            listening = rookProtocol.events(Position.CLIENT).register(listeners::register);
        }
    }

    private synchronized void remove(ReplayViewer viewer) {
        viewers.remove(viewer.user(), viewer);
        if (viewers.isEmpty() && listening != null) {
            listening.unregister();
            listening = null;
        }
    }
}
