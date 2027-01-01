/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.sculk;

import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;

public record ShriekParticle(int delay) implements Particle {
    @Override
    public ParticleType type() {
        return ParticleType.SHRIEK;
    }
}
