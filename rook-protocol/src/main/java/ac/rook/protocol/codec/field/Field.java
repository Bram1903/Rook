/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field;

public sealed interface Field
        permits IntField, LongField, FloatField, DoubleField, BooleanField, ObjectField, NullableField {
    int MAX_FIELDS = Long.SIZE;

    int index();

    default long bit() {
        return 1L << index();
    }
}
