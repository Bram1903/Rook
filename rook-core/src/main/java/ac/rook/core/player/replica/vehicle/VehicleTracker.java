/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.replica.level.LevelListener;
import ac.rook.core.player.replica.movement.teleport.Teleports;
import ac.rook.core.player.replica.vehicle.move.input.Rowing;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.packet.play.clientbound.player.SetHealth;
import org.jspecify.annotations.Nullable;

public final class VehicleTracker implements LevelListener {

    // LocalPlayer.tickDeath removes the player in its 20th tick dead
    private static final int DEATH_TICKS = 20;

    private final Vehicle vehicle;
    private final Teleports teleports;
    private final Transactions transactions;
    private final ClientTicks ticks;
    private int updates;
    private int revivedAt;

    public VehicleTracker(Vehicle vehicle, Teleports teleports, Transactions transactions, ClientTicks ticks) {
        this.vehicle = vehicle;
        this.teleports = teleports;
        this.transactions = transactions;
        this.ticks = ticks;
    }

    // Entity.startRiding, at a passengers packet that names the player
    public void startRiding(TrackedEntity ridden) {
        Rowing rowing = vehicle.moves().rowing();
        transactions.queueToPrePing(rowing::mountSent);
        transactions.queueToPostPing(rowing::mountReceived);
        ride(ridden);
    }

    // a passengers packet of the vehicle that leaves the player out, ejectPassengers, or the vehicle's removal,
    // Entity.setRemoved, which makes every passenger stop riding
    public void stopRiding(TrackedEntity ridden) {
        if (vehicle.newest() == ridden) {
            ride(null);
        }
    }

    // a dead player's client removes it in its 20th tick dead, and Entity.setRemoved stops it riding with no packet.
    // The tick is counted from the ping after the health, the last the client may have taken it before. It may be off
    // within that tick, counted from the ping ahead of the health, and sends its own position then
    public void setHealth(SetHealth packet, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        int update = ++updates;
        if (packet.health() > 0.0F) {
            transactions.queueToPrePing(() -> revivedAt = Math.max(revivedAt, update));
        } else {
            transactions.queueToPrePing(
                    () -> ticks.queueToTickEnd(DEATH_TICKS - 1, () -> mayBeRemovedByClient(update)));
            transactions.queueToPostPing(() -> ticks.queueToTickEnd(DEATH_TICKS, () -> removedByClient(update)));
        }
    }

    // handleRespawn makes a new LocalPlayer, which rides nothing
    public void respawn(AfterContext context) {
        if (!context.cancelled()) {
            newPlayer();
        }
    }

    // a new ClientLevel holds no entity for the player to ride
    @Override
    public void newLevel() {
        newPlayer();
    }

    private void newPlayer() {
        revivedAt = ++updates;
        ride(null);
        teleports.changedVehicle();
    }

    // Entity.startRiding, which first stops riding any other, and stopRiding
    private void ride(@Nullable TrackedEntity ridden) {
        if (ridden != vehicle.newest()) {
            vehicle.set(ridden);
            teleports.changedVehicle();
        }
    }

    // also where the server has it off already and the client does not know yet
    private void mayBeRemovedByClient(int diedAt) {
        if (diedAt > revivedAt && vehicle.riding().canBeTrue()) {
            vehicle.mayBeSetByClient(null);
        }
    }

    private void removedByClient(int diedAt) {
        if (diedAt > revivedAt && vehicle.riding().canBeTrue()) {
            vehicle.setByClient(null);
        }
    }
}
