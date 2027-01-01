/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation;

import ac.rook.core.mitigation.MitigationActions;
import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.plugin.api.user.PaperRookUsers;
import ac.rook.plugin.mitigation.setback.CameraTeleport;
import ac.rook.plugin.mitigation.setback.ServerTeleports;
import ac.rook.plugin.mitigation.setback.SetbackTeleport;
import ac.rook.plugin.mitigation.setback.VehicleTeleport;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.paper.PaperProtocol;
import ac.rook.protocol.user.ProtocolUser;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

public final class PaperMitigationActions implements MitigationActions {

    private final Plugin plugin;
    private final RookProtocol rookProtocol;
    private final PaperRookUsers users;
    private final ServerTeleports teleports;

    public PaperMitigationActions(
            Plugin plugin, RookProtocol rookProtocol, PaperRookUsers users, ServerTeleports teleports) {
        this.plugin = plugin;
        this.rookProtocol = rookProtocol;
        this.users = users;
        this.teleports = teleports;
    }

    @Override
    public void stop(ProtocolUser user, MitigationType type) {
        switch (type) {
            case ITEM_USE ->
                runFor(user, player -> {
                    if (player.hasActiveItem()) {
                        player.clearActiveItem();
                        resyncInventoryAtItsPace(user);
                    }
                });
            case RIDE -> runFor(user, Player::leaveVehicle);
            default -> {}
        }
    }

    // megabytes for a full inventory, so it waits its turn with the others the player is sent again
    private void resyncInventoryAtItsPace(ProtocolUser user) {
        users.of(user)
                .map(PaperRookUsers::access)
                .ifPresent(access -> access.change(
                        (player, _) -> player.packetCancels().inventoryResync().request()));
    }

    @Override
    public void resyncInventory(ProtocolUser user) {
        runFor(user, Player::updateInventory);
    }

    @Override
    public void clearKnownMovement(ProtocolUser user) {
        runFor(user, player -> ((CraftPlayer) player).getHandle().setKnownMovement(Vec3.ZERO));
    }

    @Override
    public void returnCamera(ProtocolUser user) {
        runFor(user, new CameraTeleport(teleports));
    }

    @Override
    public void setback(RookPlayer player, List<SetbackPosition> positions) {
        SetbackTeleport.PathEnd end = (sent, motion) -> rookProtocol.execute(
                player.user(), () -> player.simulation().setback().endPath(positions, sent, motion));
        Player bukkit = player(player.user());
        if (bukkit == null) {
            end.reached(0, Vector3d.ZERO);
            return;
        }
        long seenUpTo = player.serverTicks().seenUpTo();
        SetbackTeleport teleport = new SetbackTeleport(bukkit, teleports, seenUpTo, positions, end);
        if (bukkit.getScheduler().runAtFixedRate(plugin, teleport, teleport::retired, 1, 1) == null) {
            teleport.retired();
        }
    }

    @Override
    public void setBackVehicle(RookPlayer player, int vehicle, @Nullable SetbackPosition position) {
        runFor(
                player.user(),
                new VehicleTeleport(teleports, player.serverTicks().seenUpTo(), vehicle, position));
    }

    private void runFor(ProtocolUser user, Consumer<Player> task) {
        Player player = player(user);
        if (player != null) {
            player.getScheduler().run(plugin, _ -> task.accept(player), null);
        }
    }

    private @Nullable Player player(ProtocolUser user) {
        return plugin.isEnabled() ? PaperProtocol.player(user) : null;
    }
}
