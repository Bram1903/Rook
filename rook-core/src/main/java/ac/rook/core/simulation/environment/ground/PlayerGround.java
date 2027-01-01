/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.ground;

import ac.rook.core.entity.Entities;
import ac.rook.core.entity.position.state.Sleeping;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.replica.movement.position.Positions;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.player.replica.movement.position.UnsentPush;
import ac.rook.core.player.replica.status.flags.Flags;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.core.world.change.moving.Displacement;
import ac.rook.core.world.collision.ground.Footprint;
import ac.rook.core.world.collision.ground.GroundQuery;
import ac.rook.core.world.collision.push.PutBackQuery;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import lombok.AccessLevel;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

final class PlayerGround {

    private final RookPlayer player;
    private final Positions positions;
    private final GroundQuery query;
    private final Entities entities;
    private final PlayerSize size;
    private final EdgeStep edgeStep;
    private final LavaSink lavaSink;
    private final PutBackQuery putBack;
    private final Flags flags;
    private final Location start = new Location();
    private final Location end = new Location();
    private final Displacement shellPush = new Displacement();
    private final UnsentPush unsentPush = new UnsentPush();
    private final Footprint startFeet = new Footprint();
    private final MutableBox startBox = startFeet.box();
    private final MutableBox highestBox = MutableBox.empty();
    private final Footprint endFeet = new Footprint();
    private final MutableBox endBox = endFeet.box();

    @Getter(AccessLevel.PACKAGE)
    private final MutableBox feet = MutableBox.empty();

    private boolean entityBelow;

    PlayerGround(RookPlayer player, GroundQuery query, PlayerSize size, EdgeStep edgeStep) {
        this.player = player;
        this.positions = player.positions();
        this.query = query;
        this.entities = player.entities();
        this.size = size;
        this.edgeStep = edgeStep;
        this.lavaSink = new LavaSink(query, player.simulation().result());
        this.putBack = new PutBackQuery(player.world());
        this.flags = player.flags();
    }

    TriState ground(@Nullable PossiblePosition seat, double stepHeight) {
        SentPosition current = positions.current();
        end.position(current.x(), current.y(), current.z());
        size.standingBox(end, endBox);
        if (seat == null || current.teleported()) {
            startWherePositioned();
        } else {
            startWithin(seat);
        }
        // one that moved too little to send it has still landed under where it started
        endFeet.exact(current.positionSent() || seat == null && positions.startSent());
        TriState blocks = query.groundUnder(startFeet, endFeet);
        entityBelow = entityBelow(query.feet(startFeet, endFeet, feet));
        boolean mayStepInAir = seat == null && !edgeStep.inAir();
        edgeStep.clear();
        if (!blocks.isFalse() || entityBelow) {
            return entityBelow ? blocks.or(TriState.UNKNOWN) : blocks;
        }
        TriState sinkGround = lavaSink.mayStop(startBox, endBox)
                .or(query.steppedOver(startFeet, endFeet, stepHeight, this::entityBelow))
                .or(putBackGround())
                .or(bedGround());
        if (sinkGround.canBeTrue()) {
            return sinkGround;
        }
        mayStepInAir &=
                positions.previous().onGround() || query.mayLand(startFeet, endFeet, stepHeight, this::entityBelow);
        return mayStepInAir && edgeStep.ends(startBox, endBox, stepHeight) ? TriState.UNKNOWN : TriState.FALSE;
    }

    // ClientLevel.syncBlockState, which puts it back ahead of the move
    private TriState putBackGround() {
        PossiblePosition clickedFrom = putBack.clickedFrom(startBox);
        if (clickedFrom == null) {
            return TriState.FALSE;
        }
        startWithin(clickedFrom);
        return query.groundUnder(startFeet, endFeet).and(TriState.UNKNOWN);
    }

    // LivingEntity.setPosToBed, a player falls asleep there ahead of the move that sends it
    private TriState bedGround() {
        BlockPosition bed = flags.bed();
        if (bed == null || flags.sleeping().is(true).isFalse() || !nextTo(bed)) {
            return TriState.FALSE;
        }
        startFeet.exact(false);
        start.position(bed.x() + 0.5, end.y(), bed.z() + 0.5);
        size.standingBox(start, startBox);
        return query.groundUnder(startFeet, endFeet).and(TriState.UNKNOWN);
    }

    private boolean nextTo(BlockPosition bed) {
        Box standUp = Sleeping.findStandUpPosition(bed);
        return end.x() >= standUp.minX()
                && end.x() <= standUp.maxX()
                && end.z() >= standUp.minZ()
                && end.z() <= standUp.maxZ();
    }

    private void startWherePositioned() {
        start.position(positions.startX(), positions.startY(), positions.startZ());
        size.standingBox(start, startBox);
        startFeet.exact(positions.startSent());
    }

    // positions has where the player got on, it sends none while it rides
    private void startWithin(PossiblePosition seat) {
        startFeet.exact(false);
        start.position(seat.minX(), seat.minY(), seat.minZ());
        size.standingBox(start, startBox);
        start.position(seat.maxX(), seat.maxY(), seat.maxZ());
        startBox.minmax(size.standingBox(start, highestBox));
    }

    private boolean entityBelow(MutableBox feet) {
        return entities.mayCarry(feet);
    }

    TriState startGround() {
        startWherePositioned();
        return entityBelow(query.feet(startFeet, startFeet, feet))
                ? TriState.UNKNOWN
                : query.groundUnder(startFeet, startFeet);
    }

    TriState unsentGround() {
        SentPosition current = positions.current();
        startWherePositioned();
        end.position(current.x(), current.y(), current.z());
        size.standingBox(end, endBox);
        endFeet.exact(positions.startSent());
        return entityBelow(query.feet(startFeet, endFeet, feet))
                ? TriState.UNKNOWN
                : query.groundUnder(startFeet, endFeet);
    }

    // a piston, a ShulkerBoxBlockEntity and a Shulker move whom they push with Entity.move, which looks for the ground
    // again
    boolean mayChangeUnsent(boolean sendsBeforeBlockEntities) {
        SentPosition previous = positions.previous();
        if (previous.onGround()) {
            // a teleport puts back the position alone
            return positions.current().teleported()
                    && !unsentPush.of(player, previous).isZero();
        }
        startWherePositioned();
        startFeet.exact(false);
        shellPush.clear();
        entities.shellsPushOn(startBox, shellPush);
        boolean pushed = !shellPush.isZero() || sendsBeforeBlockEntities && query.mayBePushedDown(startBox);
        return pushed
                && (entities.mayCarry(query.feet(startFeet, startFeet, feet))
                        || query.groundUnder(startFeet, startFeet).canBeTrue());
    }

    boolean onServerGround() {
        return query.serverGround(startFeet, endFeet).isTrue();
    }

    boolean predictedOnly() {
        return !entityBelow && query.serverGround(startFeet, endFeet).isFalse();
    }
}
