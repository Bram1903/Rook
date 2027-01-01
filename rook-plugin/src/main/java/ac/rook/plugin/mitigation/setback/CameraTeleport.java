/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.setback;

import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.util.function.Consumer;

// ServerPlayer.setCamera, for a plugin that sent its camera back alone
public final class CameraTeleport implements Consumer<Player> {

    private final ServerTeleports teleports;

    public CameraTeleport(ServerTeleports teleports) {
        this.teleports = teleports;
    }

    @Override
    public void accept(Player player) {
        ServerPlayer handle = ((CraftPlayer) player).getHandle();
        teleports.setBack(player, () -> SetbackTeleport.send(handle, handle.position(), Vec3.ZERO));
        handle.connection.send(new ClientboundSetCameraPacket(handle));
        handle.connection.resetPosition();
    }
}
