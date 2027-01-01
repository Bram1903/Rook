/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute;

import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.attribute.value.AttributeCalculation;

import java.util.List;
import java.util.Map;

public final class AttributeLists {
    private final List<Map<Attribute, RangedAttribute>> rangeLists;
    private final List<DefaultAttributes> entityLists;

    public AttributeLists(List<Map<Attribute, RangedAttribute>> rangeLists, List<DefaultAttributes> entityLists) {
        this.rangeLists = List.copyOf(rangeLists);
        this.entityLists = List.copyOf(entityLists);
    }

    public int rangeListCount() {
        return rangeLists.size();
    }

    public int entityListCount() {
        return entityLists.size();
    }

    public AttributeRanges ranges(int list) {
        return new AttributeRanges(rangeLists.get(list), new AttributeCalculation());
    }

    public DefaultAttributes defaults(int list) {
        return entityLists.get(list);
    }
}
