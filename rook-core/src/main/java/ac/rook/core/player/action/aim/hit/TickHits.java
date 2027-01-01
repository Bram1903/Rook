/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.hit;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public abstract class TickHits<H> {

    private final Supplier<H> create;
    private List<H> added = new ArrayList<>();
    private List<H> ended = new ArrayList<>();
    private int addedCount;
    private int endedCount;
    private long tick = -1;

    protected TickHits(Supplier<H> create) {
        this.create = create;
    }

    public final int count() {
        return endedCount;
    }

    public final H get(int index) {
        return ended.get(Objects.checkIndex(index, endedCount));
    }

    public final long tick() {
        return tick;
    }

    public void tickEnd(long tick) {
        List<H> before = ended;
        ended = added;
        added = before;
        endedCount = addedCount;
        addedCount = 0;
        this.tick = tick;
    }

    protected final H next() {
        if (addedCount == added.size()) {
            added.add(create.get());
        }
        return added.get(addedCount++);
    }

    protected final int addedCount() {
        return addedCount;
    }

    protected final H added(int index) {
        return added.get(Objects.checkIndex(index, addedCount));
    }
}
