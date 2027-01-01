/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.network.profile;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.string.StringCodec;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.UUID;

public final class GameProfileCodec implements Codec<GameProfile> {
    private static final Codec<String> NAME = new StringCodec(16);
    // the profile of a list entry takes its UUID from the entry
    private static final UUID FROM_THE_ENTRY = new UUID(0, 0);
    private static final int MAX_CHARACTERS = StringCodec.MAX_CHARACTERS;

    private final @Nullable Codec<UUID> id;
    private final @Nullable Codec<List<ProfileProperty>> properties;

    private GameProfileCodec(@Nullable Codec<UUID> id, @Nullable Codec<List<ProfileProperty>> properties) {
        this.id = id;
        this.properties = properties;
    }

    public static GameProfileCodec withProperties(@Nullable Codec<UUID> id, Codec<List<ProfileProperty>> properties) {
        return new GameProfileCodec(id, properties);
    }

    public static Codec<List<ProfileProperty>> propertiesFrom1205() {
        return new ListCodec<>(new ProfilePropertyCodec(), 16);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = id == null ? index : id.skip(buffer, index, end);
        at = at < 0 ? -1 : NAME.skip(buffer, at, end);
        return at < 0 || properties == null ? at : properties.skip(buffer, at, end);
    }

    public String name(Buffer buffer, int index) {
        return NAME.decode(buffer, id == null ? index : id.skip(buffer, index, buffer.length()));
    }

    @Override
    public GameProfile decode(Buffer buffer, int index) {
        int nameAt = id == null ? index : id.skip(buffer, index, buffer.length());
        GameProfile profile =
                GameProfile.of(id == null ? FROM_THE_ENTRY : id.decode(buffer, index), NAME.decode(buffer, nameAt));
        if (properties == null) {
            return profile;
        }
        return profile.withProperties(properties.decode(buffer, NAME.skip(buffer, nameAt, buffer.length())));
    }

    @Override
    public int encode(Buffer buffer, int index, GameProfile value) {
        int at = id == null ? index : id.encode(buffer, index, value.id());
        at = NAME.encode(buffer, at, value.name());
        return properties == null ? at : properties.encode(buffer, at, value.properties());
    }
}
