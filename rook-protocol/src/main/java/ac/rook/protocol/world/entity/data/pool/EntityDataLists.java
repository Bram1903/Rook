/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.pool;

import ac.rook.protocol.world.entity.EntityType;

import java.util.List;
import java.util.Map;

public final class EntityDataLists {
    private final List<Map<EntityType, PooledEntityFields>> lists;

    public EntityDataLists(List<Map<EntityType, PooledEntityFields>> lists) {
        this.lists = List.copyOf(lists);
    }

    public int listCount() {
        return lists.size();
    }

    public Map<EntityType, PooledEntityFields> list(int list) {
        return lists.get(list);
    }
}
