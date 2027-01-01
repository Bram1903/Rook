/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.data;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.RegistryEntry;
import org.jspecify.annotations.Nullable;

import java.util.function.Function;

public final class TypedEntityDataCodec<T extends RegistryEntry> implements Codec<TypedEntityData<T>> {
    private static final String ID = "id";

    private final @Nullable Codec<T> type;
    private final Codec<CompoundTag> tag;
    private final Function<Identifier, T> entry;

    // before 1.21.9 the data is sent alone and names its type by its id, and from 1.21.9 the type comes first
    public TypedEntityDataCodec(@Nullable Codec<T> type, Codec<CompoundTag> tag, Function<Identifier, T> entry) {
        this.type = type;
        this.tag = tag;
        this.entry = entry;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = type == null ? index : type.skip(buffer, index, end);
        return at < 0 ? -1 : tag.skip(buffer, at, end);
    }

    @Override
    public TypedEntityData<T> decode(Buffer buffer, int index) {
        if (type == null) {
            CompoundTag data = tag.decode(buffer, index);
            String id = data.string(ID);
            return new TypedEntityData<>(id == null ? null : entry.apply(Identifier.parse(id)), data);
        }
        return new TypedEntityData<>(
                type.decode(buffer, index), tag.decode(buffer, type.skip(buffer, index, buffer.length())));
    }

    @Override
    public int encode(Buffer buffer, int index, TypedEntityData<T> value) {
        if (type == null) {
            return tag.encode(buffer, index, value.tag());
        }
        T written = value.type();
        if (written == null) {
            throw new IllegalArgumentException("No entity type in entity data from 1.21.9");
        }
        return tag.encode(buffer, type.encode(buffer, index, written), value.tag());
    }
}
