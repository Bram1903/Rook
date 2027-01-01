/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.defaults;

public final class ItemDefaults {
    private static final int[] NONE = new int[0];

    private final DefaultComponents pool;
    private final int[] listByItemId;

    public ItemDefaults(DefaultComponents pool, int[] listByItemId) {
        this.pool = pool;
        this.listByItemId = listByItemId;
    }

    public DefaultComponents pool() {
        return pool;
    }

    public int[] values(int itemId) {
        int list = itemId >= 0 && itemId < listByItemId.length ? listByItemId[itemId] : -1;
        return list < 0 ? NONE : pool.list(list);
    }

    public int valueOf(int itemId, int component) {
        for (int value : values(itemId)) {
            if (pool.component(value) == component) {
                return value;
            }
        }
        return -1;
    }
}
