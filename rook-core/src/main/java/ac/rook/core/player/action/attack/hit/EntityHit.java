/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.hit;

import ac.rook.core.entity.interpolation.flight.CulledPath;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.action.aim.pick.IgnoredEntities;
import ac.rook.core.ray.Ray;
import ac.rook.core.state.TriState;
import ac.rook.protocol.registry.Identifier;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

@Getter
@Setter
public final class EntityHit {

    private final PossiblePosition target = new PossiblePosition();
    private final EntityReach reach = new EntityReach();
    private final HitPoint point = new HitPoint();

    private int targetId;
    private long tick;
    private IgnoredEntities ignored = IgnoredEntities.NONE;
    private @Nullable CancelReason cancelledBy;
    private CulledPath culledPath = CulledPath.NONE;
    private boolean slowsAttacker;
    private boolean outOfInteraction;

    @Setter(AccessLevel.NONE)
    private int culledTicks;

    @Setter(AccessLevel.NONE)
    private @Nullable HitReason unknown;

    private double nearest;
    private double minDistance;
    private boolean outOfReach;
    private boolean pickedInMotion; // Entity.getKnownMovement along the look brings it in reach
    private boolean tooClose;
    private @Nullable Identifier stoppedBy;
    private @Nullable Identifier pendingBefore;

    EntityHit start(int targetId, long tick) {
        this.targetId = targetId;
        this.tick = tick;
        reach.clear();
        point.clear();
        ignored = IgnoredEntities.NONE;
        culledPath = CulledPath.NONE;
        culledTicks = 0;
        cancelledBy = null;
        slowsAttacker = false;
        outOfInteraction = false;
        unknown = null;
        minDistance = Ray.NO_HIT;
        outOfReach = false;
        tooClose = false;
        clearLook();
        return this;
    }

    private void clearLook() {
        nearest = Ray.NO_HIT;
        pickedInMotion = false;
        stoppedBy = null;
        pendingBefore = null;
    }

    public void cullTicks(int culled) {
        culledPath.move(target, culledTicks, culled);
        point.move(culledPath, culledTicks, culled);
        culledTicks = culled;
        clearLook();
    }

    public boolean missed() {
        return outOfReach || hits().isFalse() || withinReach().isFalse() || pointOffLook();
    }

    public void unknown(HitReason reason) {
        if (unknown == null) {
            unknown = reason;
        }
    }

    public @Nullable HitReason reachUnknown() {
        return unknown == null && reach.motionUnknown() ? HitReason.MOTION_UNKNOWN : unknown;
    }

    public TriState hits() {
        if (unknown != null || outOfReach) {
            return TriState.UNKNOWN;
        }
        return TriState.of(nearest != Ray.NO_HIT);
    }

    public TriState withinReach() {
        if (reachUnknown() != null) {
            return TriState.UNKNOWN;
        }
        boolean outOfRange = outOfReach || nearest != Ray.NO_HIT && distance() > maxDistance();
        return TriState.of(!outOfRange);
    }

    public double maxDistance() {
        return outOfReach || pickedInMotion ? reach.range() : reach.rangeAtRest();
    }

    // an attack range is measured to the nearest point of the target, a look to where it meets the box
    public double distance() {
        return reach.pickMayUseItem() ? minDistance : nearest;
    }

    public boolean clickable() {
        return unknown == null && !reach.pickMayUseItem() && !outOfInteraction;
    }

    public boolean pointOffLook() {
        return hits().isTrue() && point.offLook(reach.pickMayUseItem());
    }

    @Override
    public String toString() {
        return "target " + targetId + " at " + target + ", grown " + reach.margin();
    }
}
