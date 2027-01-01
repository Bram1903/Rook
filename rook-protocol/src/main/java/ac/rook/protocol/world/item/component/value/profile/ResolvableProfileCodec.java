/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.profile;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.UuidCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.string.StringCodec;
import ac.rook.protocol.network.profile.ProfileProperty;
import ac.rook.protocol.network.profile.ProfilePropertyCodec;
import ac.rook.protocol.registry.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public final class ResolvableProfileCodec implements Codec<ResolvableProfile> {
    private static final int MAX_PROPERTIES = 16;
    private static final NumberCodec FLAG = new BooleanCodec();
    private static final StringCodec NAME = new StringCodec(16);
    private static final UuidCodec ID = new UuidCodec();
    private static final NullableCodec<String> OPTIONAL_NAME = new OptionalValueCodec<>(NAME);
    private static final NullableCodec<UUID> OPTIONAL_ID = new OptionalValueCodec<>(ID);
    private static final ListCodec<ProfileProperty> PROPERTIES =
            new ListCodec<>(new ProfilePropertyCodec(), MAX_PROPERTIES);
    // a slim model is sent as true and a wide one as false
    private static final NullableCodec<PlayerModelType> MODEL = new OptionalValueCodec<>(new ConstantCodec<>(
            new BooleanCodec(), OutOfBounds.REJECT, List.of(PlayerModelType.WIDE, PlayerModelType.SLIM)));

    private final @Nullable NullableCodec<Identifier> texture;

    // from 1.21.9 a flag says whether the whole profile follows, and the parts of a skin come after it
    public ResolvableProfileCodec(@Nullable Codec<Identifier> texture) {
        this.texture = texture == null ? null : new OptionalValueCodec<>(texture);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = index;
        if (texture != null) {
            at = FLAG.skip(buffer, index, end);
            if (at >= 0 && FLAG.decode(buffer, index) != 0) {
                at = ID.skip(buffer, at, end);
                at = at < 0 ? -1 : NAME.skip(buffer, at, end);
                return skipSkin(buffer, at < 0 ? -1 : PROPERTIES.skip(buffer, at, end), end);
            }
        }
        at = at < 0 ? -1 : OPTIONAL_NAME.skip(buffer, at, end);
        at = at < 0 ? -1 : OPTIONAL_ID.skip(buffer, at, end);
        at = at < 0 ? -1 : PROPERTIES.skip(buffer, at, end);
        return texture == null ? at : skipSkin(buffer, at, end);
    }

    private int skipSkin(Buffer buffer, int index, int end) {
        int at = index;
        for (int part = 0; part < 3 && at >= 0 && texture != null; part++) {
            at = texture.skip(buffer, at, end);
        }
        return at < 0 ? -1 : MODEL.skip(buffer, at, end);
    }

    @Override
    public ResolvableProfile decode(Buffer buffer, int index) {
        boolean whole = texture != null && FLAG.decode(buffer, index) != 0;
        int at = texture == null ? index : index + Byte.BYTES;
        ResolvableProfile profile;
        if (whole) {
            int nameAt = ID.skip(buffer, at, buffer.length());
            profile = new ResolvableProfile(
                    NAME.decode(buffer, nameAt), ID.decode(buffer, at), List.of(), false, null, null, null, null);
            at = NAME.skip(buffer, nameAt, buffer.length());
        } else {
            int idAt = OPTIONAL_NAME.skip(buffer, at, buffer.length());
            profile = ResolvableProfile.of(OPTIONAL_NAME.decode(buffer, at), OPTIONAL_ID.decode(buffer, idAt));
            at = OPTIONAL_ID.skip(buffer, idAt, buffer.length());
        }
        profile = profile.withProperties(PROPERTIES.decode(buffer, at));
        return texture == null ? profile : skin(buffer, PROPERTIES.skip(buffer, at, buffer.length()), profile, texture);
    }

    private static ResolvableProfile skin(
            Buffer buffer, int index, ResolvableProfile profile, NullableCodec<Identifier> texture) {
        int capeAt = texture.skip(buffer, index, buffer.length());
        int elytraAt = texture.skip(buffer, capeAt, buffer.length());
        int modelAt = texture.skip(buffer, elytraAt, buffer.length());
        return profile.withBody(texture.decode(buffer, index))
                .withCape(texture.decode(buffer, capeAt))
                .withElytra(texture.decode(buffer, elytraAt))
                .withModel(MODEL.decode(buffer, modelAt));
    }

    @Override
    public int encode(Buffer buffer, int index, ResolvableProfile value) {
        String name = value.name();
        UUID id = value.id();
        int at = index;
        if (texture != null && !value.partial()) {
            if (name == null || id == null) {
                throw new IllegalArgumentException("Expected a name and an id in a whole profile but got " + value);
            }
            at = FLAG.encode(buffer, at, 1);
            at = NAME.encode(buffer, ID.encode(buffer, at, id), name);
        } else {
            at = texture == null ? at : FLAG.encode(buffer, at, 0);
            at = OPTIONAL_ID.encode(buffer, OPTIONAL_NAME.encode(buffer, at, name), id);
        }
        at = PROPERTIES.encode(buffer, at, value.properties());
        if (texture == null) {
            return at;
        }
        at = texture.encode(buffer, at, value.body());
        at = texture.encode(buffer, at, value.cape());
        at = texture.encode(buffer, at, value.elytra());
        return MODEL.encode(buffer, at, value.model());
    }
}
