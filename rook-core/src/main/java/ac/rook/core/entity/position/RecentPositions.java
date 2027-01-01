/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.entity.position;

import ac.rook.core.entity.update.EntityUpdate;
import ac.rook.core.entity.update.EntityUpdates;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.entity.update.SteppedPath;
import ac.rook.core.player.connection.transaction.Transactions;

final class RecentPositions {

    private RecentPositions() {}

    static boolean since(long nanos, EntityUpdates updates, Transactions transactions, PossiblePosition into) {
        boolean found = false;
        for (int index = updates.size() - 1; index >= 0; index--) {
            EntityUpdate update = updates.get(index);
            if (update instanceof EntityUpdate.Rotate || update instanceof EntityUpdate.OfFlight) {
                continue;
            }
            if (!include(update, found, into)) {
                return false;
            }
            found = true;
            boolean sentBefore = transactions.sentNanos(update.ping() + 1L) <= nanos;
            if (sentBefore) {
                return true;
            }
        }
        return false;
    }

    static boolean newest(EntityUpdates updates, PossiblePosition into) {
        for (int index = updates.size() - 1; index >= 0; index--) {
            if (include(updates.get(index), false, into)) {
                return true;
            }
        }
        return false;
    }

    private static boolean include(EntityUpdate update, boolean found, PossiblePosition into) {
        return switch (update) {
            case EntityUpdate.Move move -> include(move.x(), move.y(), move.z(), found, into);
            case EntityUpdate.SteppedMove move -> include(move.path(), found, into);
            case EntityUpdate.Sync sync -> include(sync.x(), sync.y(), sync.z(), found, into);
            default -> false;
        };
    }

    private static boolean include(SteppedPath path, boolean found, PossiblePosition into) {
        for (int step = 0; step < path.size(); step++) {
            include(path.x(step), path.y(step), path.z(step), found || step > 0, into);
        }
        return true;
    }

    private static boolean include(double x, double y, double z, boolean found, PossiblePosition into) {
        if (found) {
            into.include(x, y, z);
        } else {
            into.set(x, y, z);
        }
        return true;
    }
}
