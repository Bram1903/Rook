/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.world.entity.data.ProtocolEntityData;
import ac.rook.protocol.world.entity.data.packed.PackedItem;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ProtocolSerializers {

    private final ProtocolEntityData data;
    private final @Nullable SerializerCodec<?>[] serializers;
    private final @Nullable NullableCodec<?>[] codecs;

    public ProtocolSerializers(ProtocolIds protocol, SerializerCodecs all) {
        this.data = protocol.entityData();
        this.serializers = new SerializerCodec<?>[data.serializerCount()];
        this.codecs = new NullableCodec<?>[data.serializerCount()];

        for (int id = 0; id < codecs.length; id++) {
            String name = data.serializer(id);
            if (name == null) {
                continue;
            }
            SerializerCodec<?> serializer = all.byName(name);
            if (serializer == null) {
                throw new IllegalStateException("No codec for serializer " + name);
            }
            serializers[id] = serializer;
            codecs[id] = serializer.codec().on(protocol);
        }
    }

    public @Nullable NullableCodec<?> codec(int id) {
        return id >= 0 && id < codecs.length ? codecs[id] : null;
    }

    @SuppressWarnings("unchecked")
    public PackedItem sentTo(ProtocolSerializers target, PackedItem item) {
        NullableCodec<Object> from = (NullableCodec<Object>) codec(item.serializer());
        NullableCodec<Object> to = (NullableCodec<Object>) target.codec(item.serializer());
        if (from == null || to == null) {
            return item;
        }
        Buffer written = new Buffer();
        int length = to.encode(written, 0, from.decode(item.bytes(), item.start()));
        return new PackedItem(item.index(), item.serializer(), written, 0, length);
    }

    public Class<?> type(int id) {
        return Objects.requireNonNull(serializers[id]).type();
    }

    public int id(String name) {
        return data.serializerId(name);
    }

    public @Nullable String name(int id) {
        return data.serializer(id);
    }
}
