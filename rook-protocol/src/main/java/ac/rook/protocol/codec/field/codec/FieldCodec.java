/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.field.values.StoredValues;
import ac.rook.protocol.codec.number.NumberKind;
import ac.rook.protocol.codec.sent.NumberedCodec;
import org.jspecify.annotations.Nullable;

public interface FieldCodec extends FieldCodecByProtocol {

    long fields();

    int skip(Buffer buffer, int index, int end);

    void decode(Buffer buffer, int index, int end, StoredValues values);

    // only the field a listener reads, where the others beside it cost something to decode
    default void decodeField(int field, Buffer buffer, int index, int end, StoredValues values) {
        decode(buffer, index, end, values);
    }

    int encode(Buffer buffer, int index, FieldValues values);

    default int fixedSize() {
        return Codec.NO_FIXED_SIZE;
    }

    default @Nullable NumberKind kind() {
        return null;
    }

    default @Nullable NumberedCodec<?> numbered(int field) {
        return null;
    }

    default int numberIndex(int field, Buffer buffer, int index) {
        return index;
    }

    @Override
    default FieldCodec on(ProtocolIds protocol) {
        return this;
    }
}
