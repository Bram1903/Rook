/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute;

import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.EntityType;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public final class DefaultAttributes {
    private final Map<EntityType, Map<Attribute, Double>> byType;

    public DefaultAttributes(Map<EntityType, Map<Attribute, Double>> byType) {
        this.byType = byType;
    }

    public @Nullable Double value(EntityType entityType, Attribute attribute) {
        Map<Attribute, Double> values = byType.get(entityType);
        Double value = values == null ? null : values.get(attribute);
        return value == null || value.isNaN() ? null : value;
    }
}
