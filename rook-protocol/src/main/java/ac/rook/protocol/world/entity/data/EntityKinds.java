/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data;

import ac.rook.protocol.world.entity.EntityKind;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.pool.PooledDataField;
import ac.rook.protocol.world.entity.data.pool.PooledEntityFields;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

// a type has the fields of every class it extends, so the classes that declare them give its kinds
final class EntityKinds {
    private final Map<EntityKind, Set<EntityType>> types;

    EntityKinds(Map<EntityType, PooledEntityFields> byType) {
        Set<EntityType> minecarts = declaredBy(byType, "AbstractMinecart");
        Set<EntityType> boats = new HashSet<>(declaredBy(byType, "VehicleEntity"));
        boats.removeAll(minecarts);

        this.types = Map.of(
                EntityKind.LIVING, declaredBy(byType, "LivingEntity"),
                EntityKind.MOB, declaredBy(byType, "Mob"),
                EntityKind.BOAT, Set.copyOf(boats),
                EntityKind.MINECART, minecarts,
                EntityKind.ARROW, declaredBy(byType, "AbstractArrow"),
                EntityKind.DISPLAY, declaredBy(byType, "Display"));
    }

    boolean has(EntityType entityType, EntityKind kind) {
        return types.getOrDefault(kind, Set.of()).contains(entityType);
    }

    private static Set<EntityType> declaredBy(Map<EntityType, PooledEntityFields> byType, String owner) {
        Set<EntityType> types = new HashSet<>();
        byType.forEach((type, fields) -> {
            for (PooledDataField field : fields.fields()) {
                if (field.name().startsWith(owner + ".")) {
                    types.add(type);
                    return;
                }
            }
        });
        return Set.copyOf(types);
    }
}
