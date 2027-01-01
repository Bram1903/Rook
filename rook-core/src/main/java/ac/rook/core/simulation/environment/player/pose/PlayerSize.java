/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.player.pose;

import ac.rook.core.math.MutableBox;
import ac.rook.core.math.Span;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.core.state.PossibleState;
import ac.rook.core.state.SplitState;
import ac.rook.protocol.release.GameData;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import lombok.Getter;

import java.util.Comparator;

public final class PlayerSize {

    private static final Comparator<Double> DOUBLES = Comparator.naturalOrder();
    private static final double JUMP_THRESHOLD = 0.4; // Entity.getFluidJumpThreshold

    private final PlayerDimensions smallest;
    private final PlayerDimensions largest;
    private final PlayerDimensions nextSmallest;
    private final PlayerDimensions nextLargest;
    private final Span scales = new Span(1.0);

    @Getter
    private boolean scaleCertain = true;

    @Getter
    private double shrunkBy;

    private boolean sleeping;
    private boolean lying;
    private boolean flat;

    public PlayerSize(GameData data) {
        this.smallest = new PlayerDimensions(data).at(1.0);
        this.largest = new PlayerDimensions(data).at(1.0);
        this.nextSmallest = new PlayerDimensions(data).at(1.0);
        this.nextLargest = new PlayerDimensions(data).at(1.0);
    }

    // LivingEntity.refreshDirtyAttributes, which a new player has yet to run
    public void update(SplitState<Double> scale, boolean firstMove, boolean sleeping) {
        float before = largest.halfWidth();
        if (firstMove) {
            scales.include(1.0);
        }
        smallest.at(scales.min());
        largest.at(scales.max());
        shrunkBy = Math.max(before - largest.halfWidth(), 0.0);
        PossibleState.span(scale, DOUBLES, scales);
        nextSmallest.at(scales.min());
        nextLargest.at(scales.max());
        scaleCertain = scales.min() == scales.max();
        this.sleeping = sleeping;
        this.lying = false;
    }

    public boolean grows() {
        return nextLargest.halfWidth() > largest.halfWidth();
    }

    public void lyingPose(boolean possible) {
        lying = possible;
    }

    public void flatPose(boolean possible) {
        flat = possible;
    }

    public float minHeight() {
        if (sleeping) {
            return smallest.sleepingHeight();
        }
        float upright = flat ? smallest.minHeight() : smallest.crouchingHeight();
        return lying ? Math.min(upright, lyingHeight()) : upright;
    }

    private float lyingHeight() {
        return Math.min(smallest.dyingHeight(), smallest.sleepingHeight());
    }

    public float maxHeight() {
        return sleeping ? largest.sleepingHeight() : largest.standingHeight();
    }

    public Span fluidJumpThreshold(Span into) {
        if (sleeping) {
            return into.set(fluidJumpThreshold(smallest.sleepingEye()));
        }
        return into.set(fluidJumpThreshold(smallest.minEye()), fluidJumpThreshold(largest.maxEye()));
    }

    public float minEye(boolean flat) {
        if (sleeping || lying) {
            return 0.0F;
        }
        return flat ? smallest.minEye() : smallest.crouchingEye();
    }

    public float maxHalfWidth() {
        return sleeping ? largest.sleepingHalfWidth() : largest.halfWidth();
    }

    public MutableBox largestBox(Location at, MutableBox into) {
        return box(at, maxHalfWidth(), maxHeight(), into);
    }

    public MutableBox largestBox(Location at, Pose tallest, MutableBox into) {
        if (sleeping || tallest == Pose.STANDING) {
            return largestBox(at, into);
        }
        float height = tallest == Pose.CROUCHING ? largest.crouchingHeight() : largest.minHeight();
        return box(at, largest.halfWidth(), height, into);
    }

    public MutableBox smallestBox(Location at, MutableBox into) {
        return box(at, minHalfWidth(), minHeight(), into);
    }

    private float minHalfWidth() {
        if (sleeping) {
            return smallest.sleepingHalfWidth();
        }
        float upright = smallest.halfWidth();
        return lying ? Math.min(upright, lyingHalfWidth()) : upright;
    }

    private float lyingHalfWidth() {
        return Math.min(smallest.dyingHalfWidth(), smallest.sleepingHalfWidth());
    }

    public MutableBox standingBox(Location at, MutableBox into) {
        return box(at, nextLargest.halfWidth(), nextLargest.standingHeight(), into);
    }

    public MutableBox crouchingBox(Location at, MutableBox into) {
        return box(at, nextLargest.halfWidth(), nextLargest.crouchingHeight(), into);
    }

    public MutableBox smallestCrouchingBox(Location at, MutableBox into) {
        return box(at, nextSmallest.halfWidth(), nextSmallest.crouchingHeight(), into);
    }

    public MutableBox swimmingBox(Location at, MutableBox into) {
        return box(at, nextLargest.halfWidth(), nextLargest.minHeight(), into);
    }

    public MutableBox smallestSwimmingBox(Location at, MutableBox into) {
        return box(at, nextSmallest.halfWidth(), nextSmallest.minHeight(), into);
    }

    private static double fluidJumpThreshold(float eyeHeight) {
        return eyeHeight < JUMP_THRESHOLD ? 0.0 : JUMP_THRESHOLD;
    }

    private static MutableBox box(Location at, float halfWidth, float height, MutableBox into) {
        return into.set(
                at.x() - halfWidth,
                at.y(),
                at.z() - halfWidth,
                at.x() + halfWidth,
                at.y() + height,
                at.z() + halfWidth);
    }
}
