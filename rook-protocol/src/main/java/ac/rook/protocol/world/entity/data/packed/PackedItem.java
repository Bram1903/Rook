/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.packed;

import ac.rook.protocol.codec.Buffer;

public record PackedItem(int index, int serializer, Buffer bytes, int start, int end) {}
