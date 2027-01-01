/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.world.player.inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

record OpenContainer(int id, List<RecordedItem> items) {

    private static final int NO_ID = -1;

    static OpenContainer none() {
        return new OpenContainer(NO_ID, List.of());
    }

    static OpenContainer ofSize(int id, int size) {
        return new OpenContainer(id, new ArrayList<>(Collections.nCopies(size, RecordedItem.NONE)));
    }

    int size() {
        return items.size();
    }

    OpenContainer copy() {
        return new OpenContainer(id, new ArrayList<>(items));
    }
}
