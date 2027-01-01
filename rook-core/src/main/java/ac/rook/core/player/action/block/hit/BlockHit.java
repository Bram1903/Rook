/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.player.action.aim.hit.ClickedPoint;
import ac.rook.core.player.action.aim.pick.IgnoredEntities;
import ac.rook.core.ray.Ray;
import ac.rook.core.state.TriState;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.registry.Identifier;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

@Getter
@Setter
public final class BlockHit {

    public enum Kind {
        START_DESTROY,
        STOP_DESTROY,
        USE_ITEM_ON;

        public boolean breaks() {
            return this != USE_ITEM_ON;
        }
    }

    public static final double ROUNDING = 1.0E-5; // FriendlyByteBuf.writeBlockHitResult sends floats

    private final ClickedPoint point = new ClickedPoint();
    private final PossiblePosition behindBorder = new PossiblePosition();

    private Kind kind = Kind.USE_ITEM_ON;
    private int x;
    private int y;
    private int z;
    private Direction face = Direction.DOWN;
    private long tick;
    private int sequence;
    private IgnoredEntities ignored = IgnoredEntities.NONE;
    private boolean endsUse;
    private TriState swings = TriState.UNKNOWN;

    private PossibleBlock block = PossibleBlock.UNKNOWN;
    private double range;
    private boolean cutOff;
    private boolean offBorder;
    private boolean withoutOutline;
    private boolean faceHidden;

    @Setter(AccessLevel.NONE)
    private @Nullable BlockHitReason unknown;

    private @Nullable BlockHitReason faceUnknown;
    private double nearest;
    private double minDistance;
    private boolean faceHit;
    private boolean hitFromSent;
    private boolean hitFromUnsent;
    private double offFace;
    private @Nullable Identifier stoppedBy;

    BlockHit start(Kind kind, int x, int y, int z, Direction face, long tick) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.face = face;
        this.tick = tick;
        point.clear();
        ignored = IgnoredEntities.NONE;
        endsUse = false;
        swings = TriState.UNKNOWN;
        block = PossibleBlock.UNKNOWN;
        cutOff = false;
        offBorder = false;
        withoutOutline = false;
        faceHidden = false;
        unknown = null;
        faceUnknown = null;
        nearest = Ray.NO_HIT;
        minDistance = 0.0;
        faceHit = false;
        hitFromSent = false;
        hitFromUnsent = false;
        offFace = 0.0;
        stoppedBy = null;
        return this;
    }

    public void hitFrom(boolean unsent) {
        hitFromSent |= !unsent;
        hitFromUnsent |= unsent;
    }

    public void unknown(BlockHitReason reason) {
        if (unknown == null) {
            unknown = reason;
        }
    }

    public TriState hits() {
        if (unknown != null) {
            return TriState.UNKNOWN;
        }
        return TriState.of(nearest != Ray.NO_HIT);
    }

    public TriState hitsFace() {
        TriState hits = hits();
        if (!hits.isTrue()) {
            return hits;
        }
        return faceUnknown != null ? TriState.UNKNOWN : TriState.of(faceHit);
    }

    public TriState withinReach() {
        if (unknown != null) {
            return TriState.UNKNOWN;
        }
        return TriState.of(nearest == Ray.NO_HIT || nearest < range);
    }

    public boolean outOfReach() {
        return !withoutOutline && minDistance > range;
    }

    public boolean ignoredEntity() {
        return ignored != IgnoredEntities.NONE;
    }

    public boolean lateOutOfReach() {
        return !unhittable() && withinReach().isFalse();
    }

    public boolean lateOffFace() {
        return !unhittable() && hitsFace().isFalse();
    }

    public boolean missesFromPosition() {
        return withoutOutline || faceHidden;
    }

    public boolean unhittable() {
        return missesFromPosition() || offBorder || outOfReach();
    }

    public boolean pointOffFace() {
        return offFace > ROUNDING;
    }

    // only from a place the server does not know of
    public boolean onlyUnsent() {
        return hitFromUnsent && !hitFromSent;
    }

    // needs the look alone, so a block that is not certain has it too
    public boolean pointOffLook() {
        return !cutOff && unknown == null && !unhittable() && !hitsFace().isFalse() && point.offLook();
    }

    @Override
    public String toString() {
        return kind + " at " + x + " " + y + " " + z + " " + face + ", " + block;
    }
}
