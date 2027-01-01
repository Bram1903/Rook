/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.setback.position;

import org.jspecify.annotations.Nullable;

final class SavedPosition {

    private final AcceptedPosition position = new AcceptedPosition();
    private boolean saved;

    void save(@Nullable AcceptedPosition from) {
        saved = from != null;
        if (from != null) {
            position.set(from);
        }
    }

    void clear() {
        saved = false;
    }

    @Nullable
    AcceptedPosition get() {
        return saved ? position : null;
    }

    void placementsEnded(int upTo) {
        position.placementsEnded(upTo);
    }

    void placementCancelled() {
        position.placementCancelled();
    }
}
