/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.packet.movement.teleport;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PositionCheck;
import ac.rook.core.check.type.tick.TickEndCheck;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.Span;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.movement.position.UnsentPush;
import ac.rook.core.player.replica.movement.teleport.Teleport;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.state.TriState;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.entity.movement.Relative;

public final class TeleportPosition implements PositionCheck, TickEndCheck {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.PACKET, "Teleport", "Position", "Accepted a teleport at the wrong position")
            .alertAt(1, 5)
            .banAt(20);

    private static final double LOADING_DRIFT = 1.0; // of a boat, whose driver sends no move while its level loads

    private final UnsentPush unsentPush = new UnsentPush();
    private final PossiblePosition lastSeat = new PossiblePosition();
    private final PossiblePosition standing = new PossiblePosition();
    private boolean rode;
    private boolean rodeSincePosition;
    private boolean accepted; // another in this tick, ahead of Entity.rideTick

    // ClientPacketListener.handleMovePlayer
    @Override
    public void position(RookPlayer player, double x, double y, double z) {
        Teleport teleport = player.teleports().acknowledging();
        if (teleport == null) {
            return;
        }
        TriState rider = player.vehicle().riding().and(TriState.of(teleport.riding()));
        boolean unseen = rider.isTrue() && player.trackers().simulation().movedUnseen();
        boolean stays = unseen || rider.canBeTrue() && atSeat(player, x, y, z);
        accepted = true;
        if (stays) {
            return;
        }
        boolean moved =
                !teleport.relativePosition() || !sendsPosition(player) || matchesChange(player, teleport, x, y, z);
        if (teleport.matches(x, y, z) && moved && !rider.isTrue()) {
            return;
        }
        Vector3d set = teleport.position();
        String details = "sent " + x + " " + y + " " + z + ", expected " + set.x() + " " + set.y() + " " + set.z();
        flagAndMitigate(
                player,
                MitigationLadder.MOVEMENT,
                moved ? details : details + " from " + player.teleports().acknowledgedFrom());
    }

    // handleMovePlayer leaves a passenger where its last tick put it
    private boolean atSeat(RookPlayer player, double x, double y, double z) {
        PossiblePosition seat = player.vehicle().seat(player.ticks().count());
        Vector3d from = player.teleports().acknowledgedFrom();
        double margin = player.clientLoad().loaded().isTrue() ? SentPosition.THRESHOLD : LOADING_DRIFT;
        return seat != null && near(seat, x, y, z, margin)
                || rode && near(lastSeat, x, y, z, margin)
                || (accepted || !rodeSincePosition)
                        && near(standing.set(from.x(), from.y(), from.z()), x, y, z, SentPosition.THRESHOLD);
    }

    private static boolean near(PossiblePosition place, double x, double y, double z, double margin) {
        return x >= place.minX() - margin
                && x <= place.maxX() + margin
                && y >= place.minY() - margin
                && y <= place.maxY() + margin
                && z >= place.minZ() - margin
                && z <= place.maxZ() + margin;
    }

    private boolean sendsPosition(RookPlayer player) {
        Tick tick = player.simulation().result().tick();
        return tick != null
                && !rodeSincePosition
                && tick.pose()
                        .sleeping()
                        .or(tick.removed())
                        .or(tick.otherCamera())
                        .isFalse();
    }

    private boolean matchesChange(RookPlayer player, Teleport teleport, double x, double y, double z) {
        Vector3d from = player.teleports().acknowledgedFrom();
        Vector3d change = teleport.position();
        Displacement pushed = unsentPush.of(player, player.positions().current());
        return (!teleport.relative(Relative.X) || within(x - from.x() - change.x(), pushed.x()))
                && (!teleport.relative(Relative.Y) || within(y - from.y() - change.y(), pushed.y()))
                && (!teleport.relative(Relative.Z) || within(z - from.z() - change.z(), pushed.z()));
    }

    // Entity.stopRiding puts a rider beside its vehicle with no packet
    @Override
    public void tickEnd(RookPlayer player) {
        SentPosition current = player.positions().current();
        boolean sent = current.positionSent() || current.teleported();
        PossiblePosition seat = player.vehicle().seat(player.ticks().count());
        rode = seat != null;
        if (rode) {
            lastSeat.set(seat);
        }
        accepted = false;
        rodeSincePosition = player.vehicle().riding().canBeTrue() || rodeSincePosition && !sent;
    }

    private static boolean within(double off, Span pushed) {
        return off >= Math.min(0.0, pushed.min()) - SentPosition.THRESHOLD
                && off <= Math.max(0.0, pushed.max()) + SentPosition.THRESHOLD;
    }
}
