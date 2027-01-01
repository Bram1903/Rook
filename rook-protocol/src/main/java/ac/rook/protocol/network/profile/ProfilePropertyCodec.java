/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.profile;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.string.StringCodec;

public final class ProfilePropertyCodec implements Codec<ProfileProperty> {
    private final Codec<String> name;
    private final Codec<String> value;
    private final NullableCodec<String> signature;

    public ProfilePropertyCodec() {
        this.name = new StringCodec(64);
        this.value = new StringCodec();
        this.signature = new OptionalValueCodec<>(new StringCodec(1024));
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = name.skip(buffer, index, end);
        at = at < 0 ? -1 : value.skip(buffer, at, end);
        return at < 0 ? -1 : signature.skip(buffer, at, end);
    }

    @Override
    public ProfileProperty decode(Buffer buffer, int index) {
        int valueAt = name.skip(buffer, index, buffer.length());
        int signatureAt = value.skip(buffer, valueAt, buffer.length());
        return new ProfileProperty(
                name.decode(buffer, index), value.decode(buffer, valueAt), signature.decode(buffer, signatureAt));
    }

    @Override
    public int encode(Buffer buffer, int index, ProfileProperty property) {
        int at = name.encode(buffer, index, property.name());
        at = value.encode(buffer, at, property.value());
        return signature.encode(buffer, at, property.signature());
    }
}
