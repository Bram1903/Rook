/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.options;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.world.particle.Particle;

public interface OptionsCodec {

    int skip(Buffer buffer, int index, int end);

    Particle decode(Buffer buffer, int index);

    int encode(Buffer buffer, int index, Particle particle);
}
