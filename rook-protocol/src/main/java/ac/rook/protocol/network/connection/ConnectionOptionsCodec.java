/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.connection;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.constant.ConstantSetCodec;
import ac.rook.protocol.codec.number.signed.ByteCodec;
import ac.rook.protocol.codec.sent.NumberedCodec;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Set;

public final class ConnectionOptionsCodec implements Codec<Set<ConnectionOption>> {
    private static final Codec<Set<ConnectionOption>> BITS =
            new ConstantSetCodec<>(new ByteCodec(), List.of(ConnectionOption.ENCRYPTION, ConnectionOption.COMPRESSION));

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return BITS.skip(buffer, index, end);
    }

    @Override
    public Set<ConnectionOption> decode(Buffer buffer, int index) {
        return BITS.decode(buffer, index);
    }

    @Override
    public int encode(Buffer buffer, int index, Set<ConnectionOption> value) {
        return BITS.encode(buffer, index, value);
    }

    @Override
    public @Nullable NumberedCodec<Set<ConnectionOption>> numbered() {
        return BITS.numbered();
    }
}
