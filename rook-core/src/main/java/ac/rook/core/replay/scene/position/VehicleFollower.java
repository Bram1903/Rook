/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.scene.position;

import ac.rook.core.replay.scene.update.PacketQueue;
import ac.rook.core.replay.scene.update.ScenePart;
import ac.rook.core.replay.world.RecordedWorld;
import ac.rook.core.replay.world.entity.move.EntityPosition;
import org.jspecify.annotations.Nullable;

// a server sends no steps for a vehicle to the client that steers it
public final class VehicleFollower implements ScenePart {

    private final RecordedWorld world;
    private final PositionSync sync;
    private final PacketQueue queue;
    private @Nullable Steered sent;

    public VehicleFollower(RecordedWorld world, PositionSync sync, PacketQueue queue) {
        this.world = world;
        this.sync = sync;
        this.queue = queue;
        this.sent = steered();
    }

    @Override
    public void update() {
        Steered now = steered();
        if (sent != null && (now == null || now.id() != sent.id())) {
            release(sent.id());
        }
        if (now != null && !now.equals(sent)) {
            queue.addAll(sync.packets(now.id(), now.position()));
        }
        sent = now;
    }

    // the server's next step starts from where it had the vehicle
    private void release(int vehicleId) {
        world.entity(vehicleId)
                .map(vehicle -> vehicle.movement().sentPosition())
                .ifPresent(position -> queue.addAll(sync.packets(vehicleId, position)));
    }

    private @Nullable Steered steered() {
        return world.steeredVehicle()
                .map(vehicle -> new Steered(vehicle.id(), vehicle.position()))
                .orElse(null);
    }

    private record Steered(int id, EntityPosition position) {}
}
