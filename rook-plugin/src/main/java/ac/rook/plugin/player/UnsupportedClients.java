/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player;

import ac.rook.core.config.ConfigHolder;
import ac.rook.core.player.RookPlayerFactory;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.event.user.UserEvent;
import ac.rook.protocol.event.user.UserEventContext;
import ac.rook.protocol.event.user.UserListener;
import ac.rook.protocol.user.ProtocolUser;

final class UnsupportedClients implements UserListener<UserEventContext> {

    private final RookProtocol rookProtocol;
    private final ConfigHolder config;
    private final Text reason;

    private UnsupportedClients(RookProtocol rookProtocol, ConfigHolder config, String serverRelease) {
        this.rookProtocol = rookProtocol;
        this.config = config;
        // ServerHandshakePacketListenerImpl.handleIntention
        this.reason = Text.translatable("multiplayer.disconnect.incompatible", Text.literal(serverRelease));
    }

    public static void register(RookProtocol rookProtocol, ConfigHolder config, String serverRelease) {
        rookProtocol.events().listen(UserEvent.LOGIN, new UnsupportedClients(rookProtocol, config, serverRelease));
    }

    @Override
    public void handle(ProtocolUser user, UserEventContext context) {
        boolean checked = user.bedrock() || RookPlayerFactory.supports(user.protocol());
        if (!checked && !config.current().connection().allowUnsupportedClients()) {
            rookProtocol.disconnect(user, reason);
        }
    }
}
