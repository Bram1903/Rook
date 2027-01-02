/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

import ac.rook.core.entity.Entities;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.player.connection.update.PendingUpdates;
import ac.rook.core.player.replica.movement.rotation.SentRotations;
import ac.rook.core.player.replica.movement.rotation.ServerRotation;
import ac.rook.core.player.replica.movement.teleport.Teleport;
import ac.rook.core.player.replica.movement.teleport.Teleports;
import ac.rook.core.player.replica.movement.velocity.Velocity;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.protocol.event.packet.context.AfterContext;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.packet.play.clientbound.entity.move.TeleportEntity;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerPosition;
import ac.rook.protocol.packet.play.clientbound.player.move.PlayerRotation;
import ac.rook.protocol.packet.play.serverbound.move.AcceptTeleportation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayer;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPosition;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerPositionRotation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerRotation;
import ac.rook.protocol.packet.play.serverbound.move.MovePlayerStatusOnly;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

import java.util.Set;

public final class PositionTracker {

    private static final int NO_ID = -1; // the client accepts a vehicle's teleport with none

    private final Positions positions;
    private final SentRotations rotations;
    private final Teleports teleports;
    private final Transactions transactions;
    private final PendingUpdates<Velocity> velocities;
    private final Entities entities;
    private final MoveResponses responses;
    private final boolean sendsVehicleTeleport;
    // through 26.2 handleMovePlayer accepts with the teleport's id and then a PosRot of where the player is
    private @Nullable Teleport accepting;

    public PositionTracker(
            Positions positions,
            SentRotations rotations,
            Teleports teleports,
            Transactions transactions,
            PendingUpdates<Velocity> velocities,
            Entities entities,
            Protocol protocol) {
        this.positions = positions;
        this.rotations = rotations;
        this.teleports = teleports;
        this.transactions = transactions;
        this.velocities = velocities;
        this.entities = entities;
        this.responses = new MoveResponses(transactions);
        this.sendsVehicleTeleport = !protocol.isAtLeast(Release.V26_3);
    }

    public void movePlayerPosition(MovePlayerPosition packet) {
        MutablePosition writing = moved(TriState.TRUE);
        writing.position(packet.x(), packet.y(), packet.z());
        rotations.repeatLast();
        writing.flags(packet.onGround(), packet.horizontalCollision());
        positions.lastStatus().moved(packet.onGround(), packet.horizontalCollision());
    }

    // through 26.2 the PosRot right behind an accept is the accept's, which has where the teleport put the player
    public void movePlayerPositionRotation(MovePlayerPositionRotation packet) {
        Teleport accepted = accepting;
        accepting = null;
        if (accepted != null) {
            accept(moved(TriState.FALSE), accepted, packet.position(), packet.rotation());
            return;
        }
        Teleport ofVehicle = vehicleTeleport(packet);
        if (ofVehicle != null) {
            place(moved(TriState.FALSE), ofVehicle, packet.position(), packet.rotation());
            return;
        }
        MutablePosition writing = moved(TriState.TRUE);
        writing.position(packet.x(), packet.y(), packet.z());
        rotation(writing, packet.rotation());
        writing.flags(packet.onGround(), packet.horizontalCollision());
        positions.lastStatus().moved(packet.onGround(), packet.horizontalCollision());
    }

    // a passenger sends its rotation alone every tick, LocalPlayer.tick and from 26.3 sendChanges
    public void movePlayerRotation(MovePlayerRotation packet, TriState passenger) {
        MutablePosition writing = moved(fromTick(packet, passenger));
        if (positions.moveFromTick().isFalse()) {
            return;
        }
        rotation(writing, packet.rotation());
        writing.flags(packet.onGround(), packet.horizontalCollision());
        if (passenger.isFalse() && positions.moveFromTick().isTrue()) {
            positions.lastStatus().moved(packet.onGround(), packet.horizontalCollision());
        } else if (!passenger.isTrue()) {
            positions.lastStatus().mayHaveMoved(packet.onGround(), packet.horizontalCollision());
        }
        if (packet.onGround() || packet.horizontalCollision()) {
            writing.clearAccepted();
        }
    }

    public void movePlayerStatusOnly(MovePlayerStatusOnly packet) {
        MutablePosition writing = moved(TriState.TRUE);
        rotations.repeatLast();
        writing.flags(packet.onGround(), packet.horizontalCollision());
        positions.lastStatus().statusOnly(packet.onGround(), packet.horizontalCollision());
        writing.clearAccepted();
    }

    // from 26.3 the accept carries where the player is, and no PosRot follows it. The flags are not sent and stay
    public void acceptTeleportation(AcceptTeleportation packet, @Nullable Location newestAccepted) {
        endAccept();
        Teleport accepted = teleports.accept(packet.id());
        if (accepted == null) {
            return;
        }
        teleports.land(accepted, newestAccepted, startOf(positions.writing()));
        Vector3d position = packet.position();
        Rotation rotation = packet.rotation();
        if (position == null || rotation == null) {
            accepting = accepted;
            return;
        }
        accept(positions.writing(), accepted, position, rotation);
    }

    // the server has the player where the teleport put it from the accept on, also where no PosRot follows
    public void endAccept() {
        Teleport accepted = accepting;
        accepting = null;
        if (accepted != null) {
            MutablePosition writing = positions.writing();
            Vector3d landed = teleports.landed();
            Vector3d position = landed != null ? landed : accepted.applyTo(startOf(writing));
            accept(writing, accepted, position, new Rotation(writing.yaw(), writing.pitch()));
        }
        teleports.acknowledging(null);
    }

    // ClientPacketListener.handleMovePlayer applies it between two ticks and accepts at once. A passenger takes no
    // position from it and accepts all the same
    public void playerPosition(PlayerPosition packet, Vehicle vehicle, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        Teleport teleport = new Teleport(
                packet.id(),
                Vector3d.of(packet.x(), packet.y(), packet.z()),
                Vector3d.of(packet.motionX(), packet.motionY(), packet.motionZ()),
                packet.rotation(),
                Set.copyOf(packet.relatives()),
                velocities.sent(),
                transactions.lastTransactionSent(),
                vehicle.sent(),
                vehicle.newest() != null);
        teleports.sent(teleport);
        transactions.queueToPostPing(() -> teleports.acceptOverdue(teleport));
    }

    public void playerRotation(PlayerRotation packet, AfterContext context) {
        if (!context.cancelled()) {
            responses.rotated(ServerRotation.of(packet));
        }
    }

    public void teleportEntity(TeleportEntity packet, AfterContext context) {
        if (!context.cancelled() && entities.entity(packet.entityId()) == null) {
            Vector3d motion = packet.motion();
            responses.vehicleTeleported(new Teleport(
                    NO_ID,
                    packet.position(),
                    motion == null ? Vector3d.of(0.0, 0.0, 0.0) : motion,
                    packet.rotation(),
                    packet.relatives(),
                    velocities.sent(),
                    transactions.lastTransactionSent(),
                    0L,
                    false));
        }
    }

    // a login packet: handleLogin makes a new LocalPlayer
    public void login(AfterContext context) {
        if (!context.cancelled()) {
            positions.newPlayer();
            newStatus();
        }
    }

    public void respawn(boolean keepsLastSent, AfterContext context) {
        if (context.cancelled()) {
            return;
        }
        newStatus();
        if (!keepsLastSent) {
            transactions.queueToPostPing(positions::respawned);
        }
    }

    // called once the checks of the tick have read it. A player that sent no position in a tick it certainly played, as
    // LocalPlayer.sendPosition has it, stands where it sent the last one, also right behind a teleport
    public void tickEnd(boolean simulatedOnFoot) {
        if (simulatedOnFoot) {
            positions.writing().clearAccepted();
        }
        positions.tickEnd();
    }

    private void newStatus() {
        transactions.queueToPrePing(positions.lastStatus()::newPlayerSent);
        transactions.queueToPostPing(positions.lastStatus()::newPlayerReceived);
    }

    // only the move packet right behind an accept is its PosRot
    private MutablePosition moved(TriState fromTick) {
        endAccept();
        positions.moveFromTick(fromTick);
        return positions.writing();
    }

    private @Nullable Teleport vehicleTeleport(MovePlayerPositionRotation packet) {
        return sendsVehicleTeleport && !packet.onGround() && !packet.horizontalCollision()
                ? responses.takeVehicleTeleport(packet.position(), packet.rotation(), startOf(positions.writing()))
                : null;
    }

    private TriState fromTick(MovePlayerRotation packet, TriState passenger) {
        boolean unchanged = passenger.isFalse() && rotations.unchanged(packet.rotation());
        return fromTick(packet, responses.rotationPending(packet.rotation()), unchanged);
    }

    // LocalPlayer.sendPosition sends no rotation that did not change
    private static TriState fromTick(MovePlayer packet, boolean mayRespond, boolean unchanged) {
        if (packet.onGround() || packet.horizontalCollision() || !mayRespond) {
            return TriState.TRUE;
        }
        return unchanged ? TriState.FALSE : TriState.UNKNOWN;
    }

    private static void rotation(MutablePosition writing, Rotation rotation) {
        writing.rotation(rotation.yaw(), rotation.pitch());
    }

    private void accept(MutablePosition writing, Teleport teleport, Vector3d position, Rotation rotation) {
        teleports.acknowledging(teleport, startOf(writing));
        place(writing, teleport, position, rotation);
    }

    private static void place(MutablePosition writing, Teleport teleport, Vector3d position, Rotation rotation) {
        writing.accept(teleport, position.x(), position.y(), position.z(), rotation.yaw(), rotation.pitch());
    }

    // the server has the player where its teleport put it
    public void acceptCancelled() {
        Teleport teleport = teleports.acknowledging();
        if (teleport != null) {
            positions.writing().acceptedPosition(teleport.applyTo(teleports.acknowledgedFrom()));
        }
    }

    private static Vector3d startOf(MutablePosition writing) {
        return writing.atAcceptedPosition()
                ? Vector3d.of(writing.acceptedX(), writing.acceptedY(), writing.acceptedZ())
                : Vector3d.of(writing.x(), writing.y(), writing.z());
    }
}
