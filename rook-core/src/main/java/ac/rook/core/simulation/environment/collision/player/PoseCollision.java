/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.player;

import ac.rook.core.math.Area;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.simulation.environment.collision.EntityColliders;
import ac.rook.core.simulation.environment.player.pose.PlayerPose;
import ac.rook.core.simulation.environment.player.pose.PlayerSize;
import ac.rook.core.simulation.tick.Tick;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.BlockCollision;
import ac.rook.core.world.collision.BlockCollisionQuery;
import ac.rook.protocol.world.entity.data.field.entity.Pose;

final class PoseCollision {

    private final BlockCollisionQuery collisionQuery;
    private final EntityColliders colliders;
    private final PlayerSize size;
    private final PlayerPose pose;

    private final MutableBox standing = MutableBox.empty();
    private final MutableBox crouching = MutableBox.empty();
    private final MutableBox swimming = MutableBox.empty();
    private final MutableBox posed = MutableBox.empty();
    private final Location at = new Location();

    private final Location stoodUpAt = new Location();
    private boolean stoodUp;
    private boolean fitStanding;

    PoseCollision(BlockCollisionQuery collisionQuery, EntityColliders colliders, PlayerSize size, PlayerPose pose) {
        this.collisionQuery = collisionQuery;
        this.colliders = colliders;
        this.size = size;
        this.pose = pose;
    }

    // LocalPlayer.aiStep, Player.updatePlayerPose
    void find(Tick tick, BlockCollision collision) {
        if (tick.pose().sleeping().isTrue()) {
            collision.poses().setAll(TriState.TRUE);
            return;
        }
        size.standingBox(tick.previous(), standing);
        size.crouchingBox(tick.previous(), crouching);
        size.swimmingBox(tick.previous(), swimming);
        boolean certain = size.scaleCertain();
        if (tick.vehicle().dismounted()) {
            Area seat = tick.vehicle().interpolation().movement();
            standing.expand(seat);
            crouching.expand(seat);
            swimming.expand(seat);
            certain &= seat.isPoint();
        }
        // ClientLevel.syncBlockState puts it where it clicked, ahead of its tick
        if (!collision.putBack().isZero()) {
            collision.poses().setAll(TriState.UNKNOWN);
            return;
        }
        collisionQuery.findPoses(standing, crouching, swimming, collision.poses());
        colliders.collectPoses(standing, crouching, swimming, collision.poses());
        if (!certain) {
            collision.poses().includeUnknown();
        }
    }

    // Player.updatePlayerPose leaves a pose that does not fit for a lower one, and any as it is where none fits
    void applyNext(Tick tick, Location end) {
        fitStanding = tick.collision().poses().standing().isTrue();
        boolean choosesPose = tick.vehicle().passenger().isFalse()
                && tick.spectator().isFalse()
                && tick.pose().sleeping().isFalse();
        stoodUp = false;
        if (!choosesPose) {
            return;
        }
        if (tick.otherCamera().canBeTrue()) {
            applyUnseen();
            return;
        }
        if (fits(size.standingBox(end, posed)).isTrue()) {
            stoodUp = true;
            stoodUpAt.position(end.x(), end.y(), end.z());
            pose.nextCrawling(TriState.FALSE);
            return;
        }
        if (!size.scaleCertain() && fits(size.smallestCrouchingBox(end, posed)).canBeTrue()) {
            pose.nextCrawling(TriState.UNKNOWN);
            pose.nextUnchanged(fits(size.swimmingBox(end, posed)));
            return;
        }
        boolean standingBlocked = blocked(posed);
        TriState fitsSwimming = fits(size.swimmingBox(end, posed));
        TriState fitsCrouching = fits(size.crouchingBox(end, posed));
        pose.nextCrawling(crawls(fitsCrouching, fitsSwimming));
        pose.nextUnchanged(fitsSwimming);
        if (standingBlocked
                && fitsSwimming.isTrue()
                && tick.collision().poses().standing().isFalse()) {
            pose.nextTallest(blocked(posed) ? Pose.SWIMMING : Pose.CROUCHING);
        }
    }

    // LocalPlayer.sendPosition sends nothing of where it chose a pose
    void applyUnseen() {
        fitStanding = false;
        stoodUp = false;
        pose.nextCrawling(TriState.UNKNOWN);
        pose.nextUnchanged(TriState.UNKNOWN);
    }

    void applySpectator(Tick tick) {
        pose.nextCrawling(standsInBlock(fits(size.swimmingBox(tick.current(), posed))));
    }

    TriState crawls(Tick tick) {
        BlockCollision collision = tick.collision();
        if (tick.vehicle().dismounted()) {
            return standsInBlock(collision.poses().swimming());
        }
        return pose.crawling(
                crawls(collision.poses().crouching(), collision.poses().swimming()));
    }

    // Player.updatePlayerPose, where a spectator and a passenger stand in a block too, unless no pose fits
    private static TriState standsInBlock(TriState fitsSwimming) {
        return fitsSwimming.isTrue() ? TriState.FALSE : TriState.UNKNOWN;
    }

    private static TriState crawls(TriState fitsCrouching, TriState fitsSwimming) {
        return fitsCrouching.not().and(fitsSwimming.isFalse() ? TriState.UNKNOWN : fitsSwimming);
    }

    private TriState fits(MutableBox posed) {
        TriState fits = collisionQuery.fits(posed);
        return colliders.mayBlock(posed) ? fits.and(TriState.UNKNOWN) : fits;
    }

    // at the end of the last tick, so Player.updatePlayerPose took the one it wanted
    boolean fitsEveryPose() {
        return stoodUp;
    }

    boolean mayCrawl(SentPosition sent) {
        return !stoodUpAt(sent) && mayNotFit(size.crouchingBox(at.position(sent.x(), sent.y(), sent.z()), posed));
    }

    // what was over the player at the end of the last tick may be gone by now
    boolean mayNotStand(SentPosition sent) {
        return !fitStanding
                || !stoodUpAt(sent) && mayNotFit(size.standingBox(at.position(sent.x(), sent.y(), sent.z()), posed));
    }

    private boolean stoodUpAt(SentPosition sent) {
        return stoodUp && stoodUpAt.x() == sent.x() && stoodUpAt.y() == sent.y() && stoodUpAt.z() == sent.z();
    }

    private boolean mayNotFit(MutableBox posed) {
        return !fits(posed).isTrue();
    }

    private boolean blocked(MutableBox posed) {
        return collisionQuery.fits(posed.deflate(SentPosition.THRESHOLD)).isFalse();
    }
}
