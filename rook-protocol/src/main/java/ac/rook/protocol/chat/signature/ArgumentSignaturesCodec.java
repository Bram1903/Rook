/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.chat.signature;

import ac.rook.protocol.chat.signature.ArgumentSignatures.Entry;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.string.StringCodec;

import java.util.List;

public final class ArgumentSignaturesCodec implements Codec<ArgumentSignatures> {
    private static final int MAX_ARGUMENTS = 8;
    private static final Codec<String> NAME = new StringCodec(16);

    private final Codec<List<Entry>> entries;

    public ArgumentSignaturesCodec(Codec<MessageSignature> signature) {
        this.entries = new ListCodec<>(new EntryCodec(signature), MAX_ARGUMENTS);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return entries.skip(buffer, index, end);
    }

    @Override
    public ArgumentSignatures decode(Buffer buffer, int index) {
        return new ArgumentSignatures(entries.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, ArgumentSignatures value) {
        return entries.encode(buffer, index, value.entries());
    }

    private record EntryCodec(Codec<MessageSignature> signature) implements Codec<Entry> {

        @Override
        public int skip(Buffer buffer, int index, int end) {
            int at = NAME.skip(buffer, index, end);
            return at < 0 ? -1 : signature.skip(buffer, at, end);
        }

        @Override
        public Entry decode(Buffer buffer, int index) {
            return new Entry(
                    NAME.decode(buffer, index), signature.decode(buffer, NAME.skip(buffer, index, buffer.length())));
        }

        @Override
        public int encode(Buffer buffer, int index, Entry value) {
            return signature.encode(buffer, NAME.encode(buffer, index, value.name()), value.signature());
        }
    }
}
