/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.profile;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.CheckedEnds;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ByteArrayCodec;
import ac.rook.protocol.world.level.time.InstantCodec;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.spec.X509EncodedKeySpec;
import java.time.Instant;

public final class ProfilePublicKeyCodec implements Codec<ProfilePublicKey> {
    private static final Codec<Instant> EXPIRES_AT = new InstantCodec();
    private static final Codec<byte[]> KEY = new ByteArrayCodec(512);
    private static final Codec<byte[]> SIGNATURE = new ByteArrayCodec(4_096);

    @Override
    public int skip(Buffer buffer, int index, int end) {
        CheckedEnds checked = buffer.checkedEnds();
        int known = checked.end(index, this);
        if (known >= 0 && known <= end) {
            return known;
        }
        int place = checked.open(index);
        int at = check(buffer, index, end);
        checked.close(place, at, this);
        return at;
    }

    private static int check(Buffer buffer, int index, int end) {
        int key = EXPIRES_AT.skip(buffer, index, end);
        int signature = key < 0 ? -1 : KEY.skip(buffer, key, end);
        if (signature < 0 || !rsaKey(KEY.decode(buffer, key))) {
            return -1;
        }
        return SIGNATURE.skip(buffer, signature, end);
    }

    @Override
    public ProfilePublicKey decode(Buffer buffer, int index) {
        int key = EXPIRES_AT.skip(buffer, index, buffer.length());
        int signature = KEY.skip(buffer, key, buffer.length());
        return ProfilePublicKey.of(
                EXPIRES_AT.decode(buffer, index), KEY.decode(buffer, key), SIGNATURE.decode(buffer, signature));
    }

    @Override
    public int encode(Buffer buffer, int index, ProfilePublicKey value) {
        int at = EXPIRES_AT.encode(buffer, index, value.expiresAt());
        at = KEY.encode(buffer, at, value.key());
        return SIGNATURE.encode(buffer, at, value.signature());
    }

    // vanilla fails on bytes that are no RSA key in its X.509 encoding
    private static boolean rsaKey(byte[] key) {
        try {
            KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(key));
            return true;
        } catch (GeneralSecurityException ignored) {
            return false;
        }
    }
}
