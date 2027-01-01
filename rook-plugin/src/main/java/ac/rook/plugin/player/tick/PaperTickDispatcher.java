/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.tick;

import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.user.attachment.Attachment;

import java.util.function.Consumer;

record PaperTickDispatcher(RookProtocol rookProtocol, Attachment<RookPlayer> players) implements TickDispatcher {

    @Override
    public void dispatch(long nanos, Consumer<RookPlayer> task) {
        rookProtocol.executeAll(players, task);
    }
}
