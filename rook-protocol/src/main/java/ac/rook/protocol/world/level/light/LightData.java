/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.light;

import ac.rook.protocol.codec.ByteSpan;

public record LightData(ByteSpan bytes) {

    // four sets of no section and two lists of no array, which are a zero each on every release
    public static final LightData EMPTY = new LightData(new ByteSpan(new byte[6]));
}
