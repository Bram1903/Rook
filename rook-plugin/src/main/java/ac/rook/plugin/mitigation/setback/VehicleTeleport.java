/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.setback;

import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

// a vehicle goes back to its place, or to where the server has it, and takes its rider along
public final class VehicleTeleport implements Consumer<Player> {

    private final ServerTeleports teleports;
    private final long seenUpTo;
    private final int id;
    private final @Nullable SetbackPosition position;

    public VehicleTeleport(ServerTeleports teleports, long seenUpTo, int id, @Nullable SetbackPosition position) {
        this.teleports = teleports;
        this.seenUpTo = seenUpTo;
        this.id = id;
        this.position = position;
    }

    @Override
    public void accept(Player player) {
        ServerPlayer rider = ((CraftPlayer) player).getHandle();
        Entity vehicle = rider.getRootVehicle();
        if (vehicle == rider) {
            return;
        }
        boolean drives = vehicle.getControllingPassenger() == rider;
        if (drives) {
            if (position != null && vehicle.getId() == id && !teleports.movedAfter(player, seenUpTo)) {
                moveBack(vehicle, position.position());
            }
            rider.connection.send(new ClientboundSetEntityMotionPacket(vehicle.getId(), Vec3.ZERO));
        }
        rider.connection.send(ClientboundMoveVehiclePacket.fromEntity(vehicle));
        if (!drives) {
            player.leaveVehicle();
        }
    }

    private static void moveBack(Entity vehicle, Vector3d position) {
        Vec3 to = new Vec3(position.x(), position.y(), position.z());
        AABB box = vehicle.getBoundingBox().move(to.subtract(vehicle.position()));
        if (ServerWay.reachable(vehicle.level(), to, box) && vehicle.level().noBlockCollision(vehicle, box)) {
            vehicle.setPos(to);
        }
    }
}
