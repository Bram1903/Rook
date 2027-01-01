/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.explosion;

import ac.rook.protocol.world.particle.Particle;

public record ExplosionParticleInfo(Particle particle, float scaling, float speed, int weight) {
    public ExplosionParticleInfo withSpeed(float speed) {
        return new ExplosionParticleInfo(particle, scaling, speed, weight);
    }
}
