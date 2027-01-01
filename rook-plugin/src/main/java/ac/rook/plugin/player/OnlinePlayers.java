/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player;

import ac.rook.core.player.RookPlayer;
import ac.rook.plugin.runtime.PacketClock;
import ac.rook.protocol.paper.PaperProtocol;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.user.attachment.Attachment;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.function.ObjLongConsumer;

public final class OnlinePlayers {

    private final Attachment<RookPlayer> players;

    public OnlinePlayers(Attachment<RookPlayer> players) {
        this.players = players;
    }

    public @Nullable RookPlayer of(Player bukkit) {
        ProtocolUser user = PaperProtocol.user(bukkit);
        return user == null ? null : user.get(players);
    }

    // on the thread of the connection, behind the login the server sent it
    public void change(Player bukkit, ObjLongConsumer<RookPlayer> change) {
        ProtocolUser user = PaperProtocol.user(bukkit);
        if (user != null) {
            user.execute(players, player -> change.accept(player, PacketClock.nanos()));
        }
    }
}
