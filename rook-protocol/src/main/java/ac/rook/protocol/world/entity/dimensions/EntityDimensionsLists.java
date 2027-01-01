/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions;

import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.dimensions.box.BoxRules;
import ac.rook.protocol.world.entity.dimensions.state.StateRules;

import java.util.List;
import java.util.Map;

public final class EntityDimensionsLists {
    private final List<Map<EntityType, TypeDimensions>> lists;

    public EntityDimensionsLists(List<Map<EntityType, TypeDimensions>> lists) {
        this.lists = List.copyOf(lists);
    }

    public int listCount() {
        return lists.size();
    }

    public ProtocolEntityDimensions list(int list, Protocol protocol) {
        return new ProtocolEntityDimensions(
                lists.get(list), new ScaleRule(), StateRules.of(protocol), BoxRules.of(protocol));
    }
}
