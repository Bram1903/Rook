/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.living;

import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.particle.Particle;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

public final class LivingEntity {
    public static final EntityDataField<Set<LivingEntityFlag>> LIVING_ENTITY_FLAGS =
            EntityDataField.of("LivingEntity.DATA_LIVING_ENTITY_FLAGS", Set.class);
    public static final EntityDataField<Float> HEALTH = EntityDataField.of("LivingEntity.DATA_HEALTH_ID", Float.class);
    public static final EntityDataField<List<Particle>> EFFECT_PARTICLES =
            EntityDataField.of("LivingEntity.DATA_EFFECT_PARTICLES", List.class);
    public static final EntityDataField<Boolean> EFFECT_AMBIENCE =
            EntityDataField.of("LivingEntity.DATA_EFFECT_AMBIENCE_ID", Boolean.class);
    public static final EntityDataField<Integer> ARROW_COUNT =
            EntityDataField.of("LivingEntity.DATA_ARROW_COUNT_ID", Integer.class);
    public static final EntityDataField<@Nullable BlockPosition> SLEEPING_POSITION =
            EntityDataField.of("LivingEntity.SLEEPING_POS_ID", BlockPosition.class);

    private LivingEntity() {}
}
