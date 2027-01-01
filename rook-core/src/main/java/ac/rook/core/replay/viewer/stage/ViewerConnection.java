/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.stage;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.replay.viewer.hud.ServerHud;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;

public record ViewerConnection(RookProtocol rookProtocol, RookPlayer player, Attachment<ServerHud> serverHuds) {

    public ProtocolUser user() {
        return player.user();
    }

    // on the thread of the connection
    public ServerHud serverHud() {
        return user().require(serverHuds);
    }
}
