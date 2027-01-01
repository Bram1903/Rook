/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class AimHistory<T> {

    private final List<T> ring;

    private int newest;
    private int count;

    public AimHistory(int maxTicks, Supplier<T> empty) {
        this.ring = new ArrayList<>(maxTicks);
        for (int index = 0; index < maxTicks; index++) {
            ring.add(empty.get());
        }
    }

    public int count() {
        return count;
    }

    // 0 is the tick that ends now
    public T get(int ticksAgo) {
        if (ticksAgo < 0 || ticksAgo >= count) {
            throw new IndexOutOfBoundsException(ticksAgo + " of " + count);
        }
        return ring.get(Math.floorMod(newest - ticksAgo, ring.size()));
    }

    public T next() {
        newest = (newest + 1) % ring.size();
        count = Math.min(count + 1, ring.size());
        return ring.get(newest);
    }

    public void clear() {
        count = 0;
    }
}
