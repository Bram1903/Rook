/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.options;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.world.particle.Particle;

public final class NoOptions implements OptionsCodec {
    private final Particle read;

    public NoOptions(Particle read) {
        this.read = read;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return index;
    }

    @Override
    public Particle decode(Buffer buffer, int index) {
        return read;
    }

    @Override
    public int encode(Buffer buffer, int index, Particle particle) {
        return index;
    }
}
