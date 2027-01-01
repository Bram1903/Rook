/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.eye;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.movement.position.UnsentPush;
import ac.rook.core.player.replica.vehicle.Vehicle;
import ac.rook.core.ray.PossibleEyes;
import ac.rook.core.state.SplitState;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.collision.push.PutBackQuery;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.EntityDimensions;
import org.jspecify.annotations.Nullable;

public final class EyePositions {

    private final RookPlayer player;
    private final UnsentPush unsentPush = new UnsentPush();
    private final PossiblePosition previousSeat = new PossiblePosition();
    private final MutableBox body = MutableBox.empty();
    private final PutBackQuery putBack;
    private long previousVersion;
    private long previousPoses;
    private boolean mayHaveRidden;
    private boolean mayHaveStood = true;

    public EyePositions(RookPlayer player) {
        this.player = player;
        this.putBack = new PutBackQuery(player.world());
    }

    public void tickEnd() {
        Vehicle vehicle = player.vehicle();
        mayHaveRidden = vehicle.riding().canBeTrue();
        mayHaveStood = vehicle.riding().canBeFalse();
        previousVersion = vehicle.seatVersion();
        previousPoses = player.flags().pose().changes();
        PossiblePosition seat = vehicle.uprightSeat(player.ticks().count() + 1);
        if (seat != null) {
            previousSeat.set(seat);
        }
    }

    // Minecraft.tick picks before the entities tick, and Entity.rideTick is what moves a passenger to its seat
    public void applyTo(PossibleEyes eyes, long tick) {
        eyes.clear();
        Vehicle vehicle = player.vehicle();
        boolean newSeat = vehicle.seatVersion() != previousVersion;
        boolean onFoot = vehicle.riding().canBeFalse() || newSeat && mayHaveStood;
        player.eye().addSeated(eyes, vehicle.mayBeFlat(), mayPoseBeSent());
        PossiblePosition seat = vehicle.uprightSeat(tick);
        if (seat != null) {
            eyes.addFeet(seat);
        }
        if (mayHaveRidden && (seat != null && newSeat || onFoot && !hasLeftSeat())) {
            eyes.addFeet(previousSeat);
        }
        if (onFoot) {
            eyes.clearHeights();
            addHeights(eyes, tick);
            addOnFoot(eyes);
        }
    }

    private boolean mayPoseBeSent() {
        SplitState<Pose> pose = player.flags().pose();
        return !pose.certain() || pose.changes() != previousPoses;
    }

    private void addHeights(PossibleEyes eyes, long tick) {
        boolean unticked = player.trackers().simulation().mayPickUnticked(tick);
        if (unticked) {
            player.eye().addUnscaled(eyes);
        }
        Pose pose = unticked ? null : certainPose();
        if (pose != null) {
            player.eye().addTo(eyes, pose);
            return;
        }
        boolean mayBeFlat = unticked
                || player.vehicle().riding().canBeTrue()
                || mayHaveRidden
                || player.trackers().simulation().mayBeFlat();
        boolean mayBeCrouching = mayBeFlat || player.trackers().simulation().mayBeCrouching();
        player.eye().addTo(eyes, mayBeCrouching, mayBeFlat);
    }

    private @Nullable Pose certainPose() {
        boolean onFoot = !mayHaveRidden && player.vehicle().riding().isFalse();
        return onFoot && !mayPoseBeSent() ? player.trackers().simulation().certainPose() : null;
    }

    // who got off without a teleport is still where the seat was
    private boolean hasLeftSeat() {
        return player.positions().current().teleported()
                || player.positions().previous().positionSent();
    }

    // ClientPacketListener.handleMovePlayer moves the player ahead of the tick
    private void addOnFoot(PossibleEyes eyes) {
        SentPosition current = player.positions().current();
        SentPosition previous = player.positions().previous();
        if (current.teleported()) {
            addAccepted(eyes, current);
            addClickedFrom(eyes);
        } else if (!mayHaveRidden || mayHaveStood || previous.positionSent()) {
            addStanding(eyes, previous);
        }
    }

    private void addStanding(PossibleEyes eyes, SentPosition previous) {
        Displacement pushed = unsentPush.of(player, previous);
        double threshold = previous.positionSent() ? 0.0 : SentPosition.THRESHOLD;
        eyes.addFeet(
                previous.x() - threshold + pushed.x().min(),
                previous.y() - threshold + pushed.y().min(),
                previous.z() - threshold + pushed.z().min(),
                previous.x() + threshold + pushed.x().max(),
                previous.y() + threshold + pushed.y().max(),
                previous.z() + threshold + pushed.z().max());
        if (previous.atAcceptedPosition()) {
            addAccepted(eyes, previous);
        }
        addClickedFrom(eyes);
    }

    public @Nullable PossiblePosition putBack() {
        return player.world().predictions().anyEnding() ? putBack.clickedFrom(startBody()) : null;
    }

    private void addClickedFrom(PossibleEyes eyes) {
        PossiblePosition clickedFrom = putBack();
        if (clickedFrom != null) {
            eyes.addUnsentFeet(clickedFrom.inflate(SentPosition.THRESHOLD));
        }
    }

    private MutableBox startBody() {
        EntityDimensions size = player.eye().largestSize();
        double halfWidth = size.width() / 2.0;
        double x = player.positions().startX();
        double y = player.positions().startY();
        double z = player.positions().startZ();
        return body.set(x - halfWidth, y, z - halfWidth, x + halfWidth, y + size.height(), z + halfWidth);
    }

    private static void addAccepted(PossibleEyes eyes, SentPosition sent) {
        double x = sent.acceptedX();
        double y = sent.acceptedY();
        double z = sent.acceptedZ();
        eyes.addFeet(x, y, z, x, y, z);
    }
}
