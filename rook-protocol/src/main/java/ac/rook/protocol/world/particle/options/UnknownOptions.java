/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.options;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.world.particle.Particle;
import ac.rook.protocol.world.particle.ParticleType;

// a type of a mod may carry options Rook does not know the length of, so nothing after it can be read
public final class UnknownOptions implements OptionsCodec {
    private final ParticleType type;

    public UnknownOptions(ParticleType type) {
        this.type = type;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return -1;
    }

    @Override
    public Particle decode(Buffer buffer, int index) {
        throw new IllegalStateException("Unknown options of " + type.identifier());
    }

    @Override
    public int encode(Buffer buffer, int index, Particle particle) {
        throw new IllegalArgumentException("Unknown options of " + type.identifier());
    }
}
