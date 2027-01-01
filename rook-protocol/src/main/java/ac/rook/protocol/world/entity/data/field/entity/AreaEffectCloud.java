/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.field.entity;

import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.particle.Particle;

public final class AreaEffectCloud {
    public static final EntityDataField<Float> RADIUS = EntityDataField.of("AreaEffectCloud.DATA_RADIUS", Float.class);
    public static final EntityDataField<Particle> PARTICLE =
            EntityDataField.of("AreaEffectCloud.DATA_PARTICLE", Particle.class);

    private AreaEffectCloud() {}
}
