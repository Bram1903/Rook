/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.color;

import ac.rook.protocol.geometry.vector.Vector3d;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;

public record TrailParticle(Vector3d target, int color, int duration) implements Particle {
    public TrailParticle {
        target = target.immutable();
    }

    @Override
    public ParticleType type() {
        return ParticleType.TRAIL;
    }
}
