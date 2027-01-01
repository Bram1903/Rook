/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.color;

import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;

public record DustColorTransitionParticle(int fromColor, int toColor, float scale) implements Particle {
    @Override
    public ParticleType type() {
        return ParticleType.DUST_COLOR_TRANSITION;
    }
}
