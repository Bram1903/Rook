/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec.flag;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.field.NullableField;

public record FlagPart<T>(int bit, NullableField<T> field, Codec<T> codec) {}
