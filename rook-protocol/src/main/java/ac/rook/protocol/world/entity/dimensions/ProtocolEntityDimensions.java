/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.dimensions;

import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.field.entity.Pose;
import ac.rook.protocol.world.entity.dimensions.box.BoxRule;
import ac.rook.protocol.world.entity.dimensions.box.BoxRules;
import ac.rook.protocol.world.entity.dimensions.state.StateRule;
import ac.rook.protocol.world.entity.dimensions.state.StateRules;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public final class ProtocolEntityDimensions {
    private final Map<EntityType, TypeDimensions> byType;
    private final ScaleRule scale;
    private final StateRules states;
    private final BoxRules boxes;

    public ProtocolEntityDimensions(
            Map<EntityType, TypeDimensions> byType, ScaleRule scale, StateRules states, BoxRules boxes) {
        this.byType = byType;
        this.scale = scale;
        this.states = states;
        this.boxes = boxes;
    }

    public @Nullable TypeDimensions type(EntityType entityType) {
        return byType.get(entityType);
    }

    public @Nullable EntityDimensions dimensions(EntityType entityType, Pose pose, EntityDimensionsContext context) {
        TypeDimensions type = byType.get(entityType);
        if (type == null) {
            return null;
        }
        EntityDimensions dimensions = type.of(pose, context.baby());
        StateRule state = states.ruleOf(entityType);
        if (state != null) {
            dimensions = state.dimensions(dimensions, pose, context);
        }
        return type.living() ? scale.scaled(entityType, dimensions, context.scale()) : dimensions;
    }

    public float scale(EntityType entityType, EntityDimensionsContext context) {
        TypeDimensions type = byType.get(entityType);
        return type != null && type.living() ? scale.scale(entityType, context.scale()) : 1.0F;
    }

    public @Nullable Box boundingBox(
            EntityType entityType, Pose pose, EntityDimensionsContext context, double x, double y, double z) {
        EntityDimensions dimensions = dimensions(entityType, pose, context);
        if (dimensions == null) {
            return null;
        }
        BoxRule rule = boxes.ruleOf(entityType);
        return rule == null ? dimensions.boundingBox(x, y, z) : rule.boundingBox(dimensions, context, x, y, z);
    }
}
