/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler.target;

import ac.rook.core.entity.interpolation.handler.InterpolationHandler;
import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.SteppedPath;
import ac.rook.core.math.Area;
import ac.rook.core.state.TriState;
import ac.rook.protocol.geometry.direction.Rotation;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public abstract class AbstractInterpolationHandler implements InterpolationHandler {

    public static final double SNAP_DISTANCE = 64.0; // ClientPacketListener, tooBigToInterpolate
    static final double SNAP_DISTANCE_SQUARED = SNAP_DISTANCE * SNAP_DISTANCE;

    private final Protocol protocol;
    protected final PossiblePosition position;
    protected final PossiblePosition target;
    private final TargetRotation targetRotation;
    private final PossiblePosition end = new PossiblePosition();
    private @Nullable PositionDelta ownMotion;

    protected AbstractInterpolationHandler(Protocol protocol, PossiblePosition position, PossiblePosition target) {
        this.protocol = protocol;
        this.position = new PossiblePosition(position);
        this.target = new PossiblePosition(target);
        this.targetRotation = new TargetRotation(protocol);
    }

    protected AbstractInterpolationHandler(AbstractInterpolationHandler other) {
        this.protocol = other.protocol;
        this.position = new PossiblePosition(other.position);
        this.target = new PossiblePosition(other.target);
        this.targetRotation = new TargetRotation(other.targetRotation);
        this.ownMotion = other.ownMotion;
    }

    protected abstract boolean startInterpolating(PossiblePosition end, @Nullable SteppedPath path);

    protected abstract void doInterpolate();

    protected abstract void cancel();

    protected abstract void addDelta(PositionDelta delta);

    protected abstract boolean sameSteps(AbstractInterpolationHandler other);

    protected abstract void includeSteps(AbstractInterpolationHandler other);

    @Override
    public final boolean interpolateTo(EntityUpdate update) {
        return switch (update) {
            case EntityUpdate.Move move -> moveOrInterpolateTo(move.end(end), null, move.rotation(), true);
            case EntityUpdate.SteppedMove move ->
                moveOrInterpolateTo(move.end(end), move.path(), move.rotation(), true);
            case EntityUpdate.Rotate rotate -> moveOrInterpolateTo(rotationEnd(), null, rotate.rotation(), true);
            case EntityUpdate.Sync sync -> handleEntityPositionSync(sync);
            case EntityUpdate.Teleport teleport -> setValuesFromPositionPacket(teleport);
            case EntityUpdate.SetPos setPos -> setPos(setPos.destination(position, end));
            case EntityUpdate.MinecartSteps _, EntityUpdate.OfFlight _ -> true;
        };
    }

    @Override
    public void startWithin(PossiblePosition bounds, PossiblePosition end, @Nullable Rotation rotation, double weight) {
        startAtEnd(end, rotation);
        position.include(bounds);
    }

    @Override
    public final void goal(PossiblePosition into) {
        into.set(hasActiveInterpolation() ? target : position);
    }

    @Override
    public final boolean endsOnRotation() {
        return NextTarget.rotationUsesPosition(protocol);
    }

    @Override
    public final boolean knowsTargetRotation() {
        return targetRotation.known();
    }

    @Override
    public final @Nullable Rotation targetRotation() {
        return targetRotation.known() ? targetRotation.toRotation() : null;
    }

    @Override
    public final void startAtEnd(PossiblePosition end, @Nullable Rotation rotation) {
        endAt(end);
        targetRotation.set(targetRotation.yaw(rotation), targetRotation.pitch(rotation), rotation != null);
    }

    @Override
    public final void interpolate() {
        if (hasActiveInterpolation()) {
            adjustTargetFromDeltas();
            doInterpolate();
        } else {
            cancel();
        }
    }

    private void adjustTargetFromDeltas() {
        if (ownMotion != null) {
            ownMotion.addTo(target);
            addDelta(ownMotion);
            ownMotion = null;
        }
    }

    @Override
    public final void driven(PossiblePosition sent, Rotation rotation, Area motion) {
        if (!hasActiveInterpolation()) {
            position.set(sent);
            return;
        }
        target.set(sent);
        targetRotation.set(rotation.yaw(), rotation.pitch(), true);
        PositionDelta moved = PositionDelta.of(motion);
        moved.addTo(position);
        ownMotion = protocol.isAtLeast(Release.V1_21_5) ? moved : null;
    }

    @Override
    public final PossiblePosition position() {
        return position;
    }

    @Override
    public final boolean sameState(InterpolationHandler other) {
        return other instanceof AbstractInterpolationHandler handler
                && handler.getClass() == getClass()
                && handler.target.sameAs(target)
                && handler.targetRotation.sameAs(targetRotation)
                && Objects.equals(handler.ownMotion, ownMotion)
                && sameSteps(handler);
    }

    @Override
    public final void includePosition(InterpolationHandler other) {
        AbstractInterpolationHandler handler = (AbstractInterpolationHandler) other;
        position.include(handler.position);
        includeSteps(handler);
    }

    @Override
    public final boolean endAfter(
            EntityUpdate update, boolean endKnown, PossiblePosition end, PossiblePosition bounds) {
        return NextTarget.after(protocol, update, endKnown, end, bounds);
    }

    private boolean handleEntityPositionSync(EntityUpdate.Sync sync) {
        return switch (position.fartherThan(sync.end(end), SNAP_DISTANCE_SQUARED)) {
            case TRUE -> setPos(end);
            case FALSE -> moveOrInterpolateTo(end, sync.path(), sync.rotation(), true);
            case UNKNOWN -> false;
        };
    }

    private boolean setValuesFromPositionPacket(EntityUpdate.Teleport teleport) {
        PossiblePosition base = relativeTeleportBase();
        boolean relativeToBox = teleport.relativePosition() && !base.isPoint();
        if (relativeToBox) {
            return false;
        }
        return switch (base.fartherThan(teleport.destination(base, end), SNAP_DISTANCE_SQUARED)) {
            case TRUE -> setPos(end);
            case FALSE -> moveOrInterpolateTo(end, null, teleport.rotation(), !teleport.relativeRotation());
            case UNKNOWN -> false;
        };
    }

    private PossiblePosition relativeTeleportBase() {
        boolean addsToLerpTarget = protocol.isBefore(Release.V1_21_5) && hasActiveInterpolation();
        return addsToLerpTarget ? target : position;
    }

    private boolean setPos(PossiblePosition destination) {
        boolean movesTarget = protocol.isAtLeast(Release.V1_21_5) && hasActiveInterpolation();
        if (movesTarget) {
            PositionDelta delta = PositionDelta.between(position, destination);
            delta.addTo(target);
            addDelta(delta);
        }
        position.set(destination);
        return true;
    }

    private boolean moveOrInterpolateTo(
            PossiblePosition end, @Nullable SteppedPath path, @Nullable Rotation rotation, boolean known) {
        boolean active = hasActiveInterpolation();
        float yaw = targetRotation.yaw(rotation);
        float pitch = targetRotation.pitch(rotation);
        boolean rotationKnown = targetRotation.known(rotation, known, active);
        boolean ignoresEqualUpdate = protocol.isAtLeast(Release.V1_21_9) && active;
        if (ignoresEqualUpdate) {
            TriState equal = equalToTarget(end, yaw, pitch, rotationKnown);
            if (!equal.isFalse()) {
                return equal.isTrue();
            }
        }
        if (!startInterpolating(end, path)) {
            return false;
        }
        target.set(end);
        targetRotation.set(yaw, pitch, rotationKnown);
        return true;
    }

    private TriState equalToTarget(PossiblePosition end, float yaw, float pitch, boolean rotationKnown) {
        TriState samePosition = end == target ? TriState.TRUE : end.samePoint(target);
        return samePosition.and(targetRotation.matches(yaw, pitch, rotationKnown));
    }

    private PossiblePosition rotationEnd() {
        boolean movesToTarget = hasActiveInterpolation() && !NextTarget.rotationUsesPosition(protocol);
        return movesToTarget ? target : end.set(position);
    }
}
