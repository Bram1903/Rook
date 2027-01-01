/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.interpolation.handler.target;

import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

final class NextTarget {

    private NextTarget() {}

    static boolean after(
            Protocol protocol, EntityUpdate update, boolean endKnown, PossiblePosition end, PossiblePosition bounds) {
        switch (update) {
            case EntityUpdate.Move move -> move.end(end);
            case EntityUpdate.SteppedMove move -> move.end(end);
            case EntityUpdate.Rotate _, EntityUpdate.OfFlight _ -> {
                return endKnown && !rotationUsesPosition(protocol);
            }
            case EntityUpdate.Sync sync -> {
                return certainlyNear(bounds, sync.end(end));
            }
            case EntityUpdate.Teleport teleport -> {
                return !teleport.relativePosition() && certainlyNear(bounds, teleport.destination(bounds, end));
            }
            case EntityUpdate.SetPos _, EntityUpdate.MinecartSteps _ -> {
                return false;
            }
        }
        return true;
    }

    static boolean rotationUsesPosition(Protocol protocol) {
        return protocol.isAtLeast(Release.V1_21_5) && protocol.isBefore(Release.V1_21_9);
    }

    private static boolean certainlyNear(PossiblePosition from, PossiblePosition to) {
        return from.fartherThan(to, AbstractInterpolationHandler.SNAP_DISTANCE_SQUARED)
                .isFalse();
    }
}
