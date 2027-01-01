/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.water;

import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;

public record BubbleColumnUpParticle(float popChance) implements Particle {
    @Override
    public ParticleType type() {
        return ParticleType.BUBBLE_COLUMN_UP;
    }
}
