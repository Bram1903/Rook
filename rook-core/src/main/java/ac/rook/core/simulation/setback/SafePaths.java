/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback;

import ac.rook.core.simulation.setback.knockback.PendingKnockbacks;
import ac.rook.core.simulation.setback.position.AcceptedPosition;
import ac.rook.core.simulation.setback.position.AcceptedPositions;
import ac.rook.core.simulation.setback.position.SafePosition;
import ac.rook.core.simulation.tick.position.Location;
import ac.rook.protocol.geometry.vector.Vector3d;
import org.jspecify.annotations.Nullable;

import java.util.List;

final class SafePaths {

    private final AcceptedPositions accepted;
    private final PendingKnockbacks knockbacks;
    private final SafePosition safePosition = new SafePosition();

    SafePaths(AcceptedPositions accepted, PendingKnockbacks knockbacks) {
        this.accepted = accepted;
        this.knockbacks = knockbacks;
    }

    List<SetbackPosition> find(AcceptedPosition last, Location now, boolean repeat, SetbackGround ground) {
        SetbackPosition onGround = findOnGround(last, now, repeat, ground);
        return onGround != null
                ? List.of(onGround)
                : fall(last.at(), last.motion().y(), last.fallen(), repeat, ground);
    }

    // as deep as the player fell, since a place from before a fall would undo it
    List<SetbackPosition> findNear(
            Location start, AcceptedPosition last, Location now, boolean repeat, SetbackGround ground) {
        Location depth = last.at();
        double fallen = last.fallen();
        SetbackPosition onGround = findOnGround(last, now, repeat, ground);
        if (onGround != null) {
            Vector3d position = onGround.position();
            depth = new Location().position(position.x(), position.y(), position.z());
            fallen = onGround.fallen();
        }
        Location near = safePosition.fallNear(start, depth, ground);
        return fall(near, last.motion().y(), fallen, repeat, ground);
    }

    // all the way at once, or a client that accepts none of its setbacks hangs in the air
    List<SetbackPosition> fall(Location from, double speed, double fallen, boolean repeat, SetbackGround ground) {
        List<SetbackPosition> path = SafePosition.isOnGround(from, ground)
                ? List.of()
                : knockbacks.fall(from, speed, fallen, repeat, ground);
        return path.isEmpty() ? List.of(safePosition.below(from, fallen, ground)) : path;
    }

    private @Nullable SetbackPosition findOnGround(
            AcceptedPosition last, Location now, boolean repeat, SetbackGround ground) {
        return safePosition.onLastGround(last, now, accepted.newestOnGround(), repeat, ground);
    }
}
