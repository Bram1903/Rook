/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.signature;

import ac.rook.protocol.chat.signature.MessageSignature.Packed;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

public final class PackedSignatureCodec implements Codec<Packed> {
    private static final NumberCodec ID = new VarIntCodec();
    private static final Codec<MessageSignature> WHOLE = MessageSignatureCodec.fixed();
    private static final int SENT_WHOLE = 0;

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = ID.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        return ID.decode(buffer, index) == SENT_WHOLE ? WHOLE.skip(buffer, at, end) : at;
    }

    @Override
    public Packed decode(Buffer buffer, int index) {
        int sent = (int) ID.decode(buffer, index);
        if (sent == SENT_WHOLE) {
            return Packed.of(WHOLE.decode(buffer, ID.skip(buffer, index, buffer.length())));
        }
        return Packed.of(sent - 1);
    }

    @Override
    public int encode(Buffer buffer, int index, Packed value) {
        MessageSignature whole = value.signature();
        int at = ID.encode(buffer, index, value.id() + 1L);
        return whole == null ? at : WHOLE.encode(buffer, at, whole);
    }
}
