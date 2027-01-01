/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.particle.options;

import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.world.particle.ParticleType;

public interface OptionsFormat {

    OptionsCodec on(ParticleType type, ProtocolIds protocol);
}
