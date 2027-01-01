/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.tick;

import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.mitigation.setback.ServerTeleports;
import ac.rook.plugin.runtime.Folia;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.user.attachment.Attachment;

import java.util.function.Consumer;

public interface TickDispatcher {

    void dispatch(long nanos, Consumer<RookPlayer> task);

    static TickDispatcher forServer(
            RookProtocol rookProtocol, Attachment<RookPlayer> players, ServerTeleports teleports) {
        return Folia.present()
                ? new FoliaTickDispatcher(players, teleports)
                : new PaperTickDispatcher(rookProtocol, players);
    }
}
