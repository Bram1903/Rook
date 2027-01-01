/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player.tick;

import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.mitigation.setback.ServerTeleports;
import ac.rook.protocol.paper.PaperProtocol;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

record FoliaTickDispatcher(Attachment<RookPlayer> players, ServerTeleports teleports) implements TickDispatcher {

    @Override
    public void dispatch(long nanos, Consumer<RookPlayer> task) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!Bukkit.isOwnedByCurrentRegion(player)) {
                continue;
            }
            teleports.follow(player, nanos);
            ProtocolUser user = PaperProtocol.user(player);
            if (user != null) {
                user.execute(players, task);
            }
        }
    }
}
