/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.sculk;

import ac.rook.protocol.world.level.gameevent.PositionSource;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;

public record VibrationParticle(PositionSource destination, int arrivalInTicks) implements Particle {

    @Override
    public ParticleType type() {
        return ParticleType.VIBRATION;
    }

    public VibrationParticle withDestination(PositionSource destination) {
        return new VibrationParticle(destination, arrivalInTicks);
    }
}
