/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use.swing;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.eye.EyePositions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.movement.position.UnsentPush;
import ac.rook.core.state.TriState;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;

import java.util.ArrayList;
import java.util.List;

// Level.isUnobstructed, with everything that may be in the way
final class PlacementSpace {

    private static final double HALF_WIDTH = 0.3F; // Player.STANDING_DIMENSIONS
    private static final double STANDING_HEIGHT = 1.8F;

    private final RookPlayer player;
    private final EyePositions eyes;
    private final UnsentPush unsentPush = new UnsentPush();
    private final MutableBox playerBox = MutableBox.empty();
    private final MutableBox entityBox = MutableBox.empty();
    private final PossiblePosition entityAt = new PossiblePosition();
    private final List<TrackedEntity> near = new ArrayList<>();

    PlacementSpace(RookPlayer player, EyePositions eyes) {
        this.player = player;
        this.eyes = eyes;
    }

    TriState isFree(AxisAlignedBox space) {
        near.clear();
        player.entities().near(space, near);
        for (int index = 0; index < near.size(); index++) {
            if (certainlyIn(near.get(index), space)) {
                return TriState.FALSE;
            }
        }
        boolean free = near.isEmpty()
                && !player.entities().mayHaveReached(space)
                && !mayBeMovedUnseen()
                && !playerBox().intersects(space);
        return free ? TriState.TRUE : TriState.UNKNOWN;
    }

    private boolean certainlyIn(TrackedEntity entity, AxisAlignedBox space) {
        long tick = player.ticks().count() + 1;
        if (!entity.present().isTrue()
                || !entity.spectator().isFalse()
                || player.hiddenCrystals().hides(entity.id(), tick).canBeTrue()) {
            return false;
        }
        PossiblePosition certain = entity.certainBox(tick, entityAt);
        return certain != null
                && !certain.inflate(-SentPosition.THRESHOLD).isInverted()
                && entityBox
                        .set(
                                certain.minX(),
                                certain.minY(),
                                certain.minZ(),
                                certain.maxX(),
                                certain.maxY(),
                                certain.maxZ())
                        .intersects(space);
    }

    private boolean mayBeMovedUnseen() {
        return player.vehicle().riding().canBeTrue()
                || eyes.putBack() != null
                || player.positions().current().teleported()
                || player.positions().previous().atAcceptedPosition()
                || player.trackers().simulation().movedUnseen();
    }

    private MutableBox playerBox() {
        SentPosition sent = player.positions().previous();
        Displacement pushed = unsentPush.of(player, sent);
        double scale = player.attributes().appliedScale().max();
        double halfWidth = HALF_WIDTH * scale + SentPosition.THRESHOLD;
        double height = STANDING_HEIGHT * scale + SentPosition.THRESHOLD;
        double sinks = sent.onGround() ? 0.0 : SentPosition.THRESHOLD;
        return playerBox.set(
                sent.x() - halfWidth + pushed.x().min(),
                sent.y() - sinks + pushed.y().min(),
                sent.z() - halfWidth + pushed.z().min(),
                sent.x() + halfWidth + pushed.x().max(),
                sent.y() + height + pushed.y().max(),
                sent.z() + halfWidth + pushed.z().max());
    }
}
