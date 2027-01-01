/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.options;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.world.particle.Particle;

public final class TypedOptions<P extends Particle> implements OptionsCodec {

    private final Class<P> type;
    private final Codec<P> codec;

    public TypedOptions(Class<P> type, Codec<P> codec) {
        this.type = type;
        this.codec = codec;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return codec.skip(buffer, index, end);
    }

    @Override
    public Particle decode(Buffer buffer, int index) {
        return codec.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, Particle particle) {
        if (!type.isInstance(particle)) {
            throw new IllegalArgumentException("Expected a " + type.getSimpleName() + " but got " + particle);
        }
        return codec.encode(buffer, index, type.cast(particle));
    }
}
