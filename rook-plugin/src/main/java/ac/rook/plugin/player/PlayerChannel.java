/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.player;

import io.netty.channel.Channel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

public final class PlayerChannel {

    private PlayerChannel() {}

    // null for a player a plugin made without one
    public static @Nullable Channel of(Player player) {
        ServerGamePacketListenerImpl listener = ((CraftPlayer) player).getHandle().connection;
        return listener == null || listener.connection == null ? null : listener.connection.channel;
    }

    public static boolean hasClient(Player player) {
        return isAccepted(of(player));
    }

    // a server's socket is the parent of every connection it accepted, and of none that a plugin made
    static boolean isAccepted(@Nullable Channel channel) {
        return channel != null && channel.parent() != null;
    }
}
