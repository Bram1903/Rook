/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.mitigation.setback;

import ac.rook.core.simulation.setback.SetbackPosition;
import ac.rook.protocol.geometry.vector.Vector3d;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

// one place a tick, as a client moves
public final class SetbackTeleport implements Consumer<ScheduledTask> {

    // after how many teleports it stopped short of the last place, and with what motion
    public interface PathEnd {

        void reached(int sent, Vector3d motion);
    }

    private static final Set<Relative> ROTATION_RELATIVE = Set.of(Relative.Y_ROT, Relative.X_ROT);
    private static final double SUPPORT_REACH = 1.0E-6; // Entity.checkSupportingBlock

    private final Player player;
    private final ServerTeleports teleports;
    private final long seenUpTo;
    private final List<SetbackPosition> path;
    private final PathEnd end;
    private int sent;
    private @Nullable AirState airState;

    public SetbackTeleport(
            Player player, ServerTeleports teleports, long seenUpTo, List<SetbackPosition> path, PathEnd end) {
        this.player = player;
        this.teleports = teleports;
        this.seenUpTo = seenUpTo;
        this.path = path;
        this.end = end;
    }

    @Override
    public void accept(ScheduledTask task) {
        Vector3d left = move(((CraftPlayer) player).getHandle());
        if (left != null) {
            end.reached(sent, left);
        }
        if (left != null || sent == path.size()) {
            task.cancel();
        }
    }

    // the player is gone
    public void retired() {
        end.reached(sent, Vector3d.ZERO);
    }

    // the motion the player goes on with where the way ends here, else null
    private @Nullable Vector3d move(ServerPlayer handle) {
        if (handle.isDeadOrDying() || handle.isPassenger()) {
            return Vector3d.ZERO;
        }
        SetbackPosition next = path.get(sent);
        if (teleports.movedAfter(player, seenUpTo) || !ServerWay.ownRegion(handle, next.position())) {
            if (sent == 0) {
                teleport(handle, handle.position(), Vector3d.ZERO);
            }
            return Vector3d.ZERO;
        }
        AirState now = AirState.of(handle);
        if (airState != null && !airState.equals(now)) {
            Vector3d motion = lastStep();
            teleport(handle, handle.position(), motion);
            return motion;
        }
        airState = now;
        return setBack(handle, next) ? null : Vector3d.ZERO;
    }

    private Vector3d lastStep() {
        if (sent < 2) {
            return Vector3d.ZERO;
        }
        Vector3d from = path.get(sent - 2).position();
        Vector3d to = path.get(sent - 1).position();
        return Vector3d.of(to.x() - from.x(), to.y() - from.y(), to.z() - from.z());
    }

    // false where something is in the way, or another plugin sends the player elsewhere
    private boolean setBack(ServerPlayer handle, SetbackPosition place) {
        Vector3d from = Vector3d.of(handle.getX(), handle.getY(), handle.getZ());
        Vector3d position = place.position();
        Vec3 to = new Vec3(position.x(), position.y(), position.z());
        boolean first = sent == 0;
        if (!first && !ServerWay.open(handle, to)) {
            return false;
        }
        double fallen = first ? place.fallenFrom(from, handle.fallDistance) : fallenOnTheWay(handle, place);
        if (!first) {
            handle.connection.resetFlyingTicks(); // counted on while the server takes no move of the client
        }
        teleport(handle, to, place.motion());
        if (!handle.position().equals(to)) {
            return false;
        }
        handle.fallDistance = fallen;
        if (fallen > 0.0 && (place.lands() || from.equals(position))) {
            land(handle);
        }
        return true;
    }

    // the server's own goes on, as it ends the fall in water that was not there before
    private static double fallenOnTheWay(ServerPlayer handle, SetbackPosition place) {
        return place.fallen() == 0.0 ? 0.0 : handle.fallDistance + place.dropped();
    }

    // ServerGamePacketListenerImpl.handleMovePlayer lands only a client that says it is on the ground
    private static void land(ServerPlayer handle) {
        AABB below = handle.getBoundingBox().move(0.0, -SUPPORT_REACH, 0.0);
        if (!handle.onClimbable() && !handle.level().noCollision(handle, below)) {
            FallLanding.land(handle);
        }
    }

    private void teleport(ServerPlayer handle, Vec3 to, Vector3d motion) {
        sent++;
        teleports.setBack(player, () -> send(handle, to, new Vec3(motion.x(), motion.y(), motion.z())));
    }

    // ServerEntity.sendChanges sends the motion the server keeps after an explosion, which a teleport overwrites
    static void send(ServerPlayer handle, Vec3 to, Vec3 motion) {
        Vec3 kept = handle.getDeltaMovement();
        handle.connection.teleport(
                new PositionMoveRotation(to, motion, 0.0F, 0.0F),
                ROTATION_RELATIVE,
                PlayerTeleportEvent.TeleportCause.PLUGIN);
        handle.setDeltaMovement(kept);
    }
}
