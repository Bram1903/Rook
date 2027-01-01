/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.knockback;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Area;
import ac.rook.core.math.Degrees;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.vehicle.update.VehicleUpdate;
import ac.rook.core.player.replica.vehicle.update.VehicleUpdates;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.simulation.velocity.knockback.Knockback;
import ac.rook.core.simulation.velocity.knockback.Knockbacks;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.Relative;
import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.Set;

public final class VehicleKnockbacks {

    private static final double MIN_DISTANCE = 1.0E-5F; // ClientPacketListener.handleMoveVehicle

    // Entity.getKnownMovement, a vehicle gets the motion its rider has after one tick on it
    private static final Area RIDER_MOTION = new Area();

    static {
        RIDER_MOTION.x().set(-0.03, 0.03);
        RIDER_MOTION.y().set(-0.08, 0.04);
        RIDER_MOTION.z().set(-0.03, 0.03);
    }

    private final VehicleUpdates updates;

    public VehicleKnockbacks(VehicleUpdates updates) {
        this.updates = updates;
    }

    // ClientPacketListener.handleMoveVehicle, and whether one put it somewhere else
    public boolean applyMoves(Location from, int vehicle) {
        boolean moved = false;
        for (int index = 0; index < updates.count(); index++) {
            VehicleUpdate update = updates.get(index);
            boolean applied = update.applied().isTrue() && update.vehicle() == vehicle && !update.ignored();
            if (applied && update.kind() == VehicleUpdate.Kind.MOVE) {
                moved |= move(
                        from, Objects.requireNonNull(update.position()), Objects.requireNonNull(update.rotation()));
            }
        }
        return moved;
    }

    private static boolean move(Location from, Vector3d to, Rotation rotation) {
        if (from.distanceTo(to) <= MIN_DISTANCE) {
            return false;
        }
        from.position(to.x(), to.y(), to.z())
                .yaw(rotation.yaw() % Degrees.FULL_CIRCLE) // Entity.absSnapRotationTo
                .pitch(rotation.pitch());
        return true;
    }

    public boolean collectTeleports(int vehicle, Location from, Area to, Area motion) {
        boolean teleports = false;
        for (int index = 0; index < updates.count(); index++) {
            VehicleUpdate update = updates.get(index);
            if (update.kind() == VehicleUpdate.Kind.TELEPORT && mayApply(update, vehicle)) {
                Vector3d position = Objects.requireNonNull(update.position());
                Set<Relative> relatives = update.relatives();
                to.x().include(position.x() + (relatives.contains(Relative.X) ? from.x() : 0.0));
                to.y().include(position.y() + (relatives.contains(Relative.Y) ? from.y() : 0.0));
                to.z().include(position.z() + (relatives.contains(Relative.Z) ? from.z() : 0.0));
                include(motion, update.motion());
                motion.include(RIDER_MOTION);
                teleports = true;
            }
        }
        return teleports;
    }

    private static void include(Area motion, @Nullable Vector3d sent) {
        if (sent != null) {
            motion.x().include(sent.x());
            motion.y().include(sent.y());
            motion.z().include(sent.z());
        }
    }

    public void applyTo(Tick tick, int vehicle, double height, MutableBox box) {
        Knockbacks knockbacks = tick.knockbacks().clear();
        for (int index = 0; index < updates.count(); index++) {
            VehicleUpdate update = updates.get(index);
            if (!mayApply(update, vehicle)) {
                continue;
            }
            switch (update.kind()) {
                case SET_MOTION -> motion(knockbacks.add(), update, Knockback.Kind.SET);
                case ADD_MOTION -> motion(knockbacks.add(), update, Knockback.Kind.ADD);
                case LAUNCH -> motion(knockbacks.add(), update, Knockback.Kind.BOAT_LAUNCH);
                case HOOK_PULL -> hookPull(knockbacks.add(), update, tick, height);
                case RAVAGER_ROAR -> {
                    if (tick.mover().living()) {
                        KnockbackSource.ravagerRoar(knockbacks.add(), update, box);
                    }
                }
                case TELEPORT, MOVE -> {}
            }
        }
    }

    private static void motion(Knockback into, VehicleUpdate update, Knockback.Kind kind) {
        Vector3d motion = Objects.requireNonNull(update.motion());
        into.set(update.number(), kind, update.applied()).motion().set(motion.x(), motion.y(), motion.z());
    }

    private static void hookPull(Knockback into, VehicleUpdate pull, Tick tick, double height) {
        PossiblePosition angler = pull.sourcePosition();
        if (angler == null) {
            into.set(pull.number(), Knockback.Kind.ADD, pull.applied());
            return;
        }
        into.set(pull.number(), Knockback.Kind.HOOK_PULL, pull.applied());
        KnockbackSource.hookPull(into, angler, Objects.requireNonNull(pull.hook()), tick, height, height);
    }

    private static boolean mayApply(VehicleUpdate update, int vehicle) {
        return update.vehicle() == vehicle && update.applied().canBeTrue();
    }
}
