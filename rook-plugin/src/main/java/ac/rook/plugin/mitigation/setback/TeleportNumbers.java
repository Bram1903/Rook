/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.setback;

import ac.rook.core.RookLogger;
import ac.rook.plugin.runtime.Folia;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.function.ToIntFunction;

// Folia raises no event for a teleport, but numbers each one it sends a player
final class TeleportNumbers {

    private static final String LAST_NUMBER = "awaitingTeleport"; // ServerGamePacketListenerImpl.internalTeleport

    private TeleportNumbers() {}

    // always the same on Paper, which has the event
    static ToIntFunction<Player> forServer() {
        if (!Folia.present()) {
            return _ -> 0;
        }
        try {
            VarHandle number = MethodHandles.privateLookupIn(ServerGamePacketListenerImpl.class, MethodHandles.lookup())
                    .findVarHandle(ServerGamePacketListenerImpl.class, LAST_NUMBER, int.class);
            return player -> (int) number.get(((CraftPlayer) player).getHandle().connection);
        } catch (NoSuchFieldException | IllegalAccessException changed) {
            RookLogger.LOG.warn("Failed to track teleports on Folia, so a setback may undo a teleport", changed);
            return _ -> 0;
        }
    }
}
