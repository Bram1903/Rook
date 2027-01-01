/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.update;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.connection.update.ServerUpdate;
import ac.rook.core.player.replica.movement.fishing.CastHook;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.Relative;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.util.Set;

@Getter
public final class VehicleUpdate extends ServerUpdate {

    public enum Kind {
        SET_MOTION,
        ADD_MOTION,
        LAUNCH,
        HOOK_PULL,
        RAVAGER_ROAR,
        TELEPORT,
        MOVE
    }

    private final Kind kind;
    private final int vehicle;
    private final @Nullable Vector3d position;
    private final @Nullable Rotation rotation;
    private final @Nullable Vector3d motion;
    private final Set<Relative> relatives;
    private final @Nullable CastHook hook;

    @Setter(AccessLevel.PACKAGE)
    private boolean responded; // by the client, to a move

    @Setter(AccessLevel.PACKAGE)
    private boolean mayBeIgnored;

    private VehicleUpdate(
            Kind kind,
            int vehicle,
            @Nullable Vector3d position,
            @Nullable Rotation rotation,
            @Nullable Vector3d motion,
            Set<Relative> relatives,
            @Nullable TrackedEntity source,
            @Nullable CastHook hook) {
        super(source);

        this.kind = kind;
        this.vehicle = vehicle;
        this.position = position;
        this.rotation = rotation;
        this.motion = motion;
        this.relatives = relatives;
        this.hook = hook;
    }

    static VehicleUpdate setMotion(int vehicle, Vector3d motion) {
        return new VehicleUpdate(Kind.SET_MOTION, vehicle, null, null, motion, Set.of(), null, null);
    }

    static VehicleUpdate addMotion(int vehicle, Vector3d impulse) {
        return new VehicleUpdate(Kind.ADD_MOTION, vehicle, null, null, impulse, Set.of(), null, null);
    }

    static VehicleUpdate launch(int vehicle, Vector3d motion) {
        return new VehicleUpdate(Kind.LAUNCH, vehicle, null, null, motion, Set.of(), null, null);
    }

    static VehicleUpdate teleport(int vehicle, Vector3d position, @Nullable Vector3d motion, Set<Relative> relatives) {
        return new VehicleUpdate(Kind.TELEPORT, vehicle, position, null, motion, Set.copyOf(relatives), null, null);
    }

    static VehicleUpdate move(int vehicle, Vector3d position, Rotation rotation) {
        return new VehicleUpdate(Kind.MOVE, vehicle, position, rotation, null, Set.of(), null, null);
    }

    static VehicleUpdate hookPull(int vehicle, CastHook hook, @Nullable TrackedEntity angler) {
        return new VehicleUpdate(Kind.HOOK_PULL, vehicle, null, null, null, Set.of(), angler, hook);
    }

    static VehicleUpdate ravagerRoar(int vehicle, @Nullable TrackedEntity ravager) {
        return new VehicleUpdate(Kind.RAVAGER_ROAR, vehicle, null, null, null, Set.of(), ravager, null);
    }

    public boolean ignored() {
        return mayBeIgnored && !responded;
    }

    boolean movesTo(double x, double y, double z) {
        return kind == Kind.MOVE && position != null && position.x() == x && position.y() == y && position.z() == z;
    }
}
