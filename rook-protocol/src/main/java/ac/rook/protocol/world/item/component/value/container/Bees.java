/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.container;

import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.item.component.value.data.TypedEntityData;

import java.util.List;

public record Bees(List<Occupant> bees) {
    public Bees {
        bees = List.copyOf(bees);
    }

    public record Occupant(TypedEntityData<EntityType> entityData, int ticksInHive, int minTicksInHive) {}
}
