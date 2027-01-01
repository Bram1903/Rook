/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.listener;

import ac.rook.core.replay.viewer.hud.ServerHud;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.Priority;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.user.attachment.Attachment;

// of every player, since nobody knows who will watch a replay
public final class ServerHudListener {

    private final Attachment<ServerHud> huds;

    public ServerHudListener(Attachment<ServerHud> huds) {
        this.huds = huds;
    }

    public void register(ListenerRegistry listeners) {
        ListenerRegistry last = listeners.priority(Priority.LATEST);
        last.listen(huds, Play.Clientbound.SET_DISPLAY_OBJECTIVE, ServerHudListener::onPacket);
        last.listen(huds, Play.Clientbound.TAB_LIST, ServerHudListener::onPacket);
        last.listen(huds, Play.Clientbound.LOGIN, (_, hud, _) -> hud.clear());
    }

    private static void onPacket(ClientboundPacket packet, ServerHud hud, ListenContext context) {
        if (!hud.onPacket(packet)) {
            context.cancel();
        }
    }
}
