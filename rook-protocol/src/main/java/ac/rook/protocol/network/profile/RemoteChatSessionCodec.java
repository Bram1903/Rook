/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.profile;

import ac.rook.protocol.chat.RemoteChatSession;
import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.UuidCodec;

import java.util.UUID;

public final class RemoteChatSessionCodec implements Codec<RemoteChatSession> {
    private static final Codec<UUID> SESSION_ID = new UuidCodec();
    private static final Codec<ProfilePublicKey> PUBLIC_KEY = new ProfilePublicKeyCodec();

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = SESSION_ID.skip(buffer, index, end);
        return at < 0 ? -1 : PUBLIC_KEY.skip(buffer, at, end);
    }

    @Override
    public RemoteChatSession decode(Buffer buffer, int index) {
        return new RemoteChatSession(
                SESSION_ID.decode(buffer, index),
                PUBLIC_KEY.decode(buffer, SESSION_ID.skip(buffer, index, buffer.length())));
    }

    @Override
    public int encode(Buffer buffer, int index, RemoteChatSession value) {
        int at = SESSION_ID.encode(buffer, index, value.sessionId());
        return PUBLIC_KEY.encode(buffer, at, value.publicKey());
    }
}
