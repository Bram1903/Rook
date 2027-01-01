/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.roar;

import java.util.ArrayList;
import java.util.List;

public final class StunnedRavagers {

    private final List<StunnedRavager> stunned = new ArrayList<>();

    public int count() {
        return stunned.size();
    }

    public StunnedRavager get(int index) {
        return stunned.get(index);
    }

    void add(StunnedRavager ravager) {
        stunned.add(ravager);
    }

    void removeOldest() {
        stunned.removeFirst();
    }
}
