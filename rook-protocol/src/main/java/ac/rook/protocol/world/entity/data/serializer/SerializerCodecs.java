/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.serializer;

import ac.rook.protocol.world.entity.data.serializer.group.EntitySerializers;
import ac.rook.protocol.world.entity.data.serializer.group.GeometrySerializers;
import ac.rook.protocol.world.entity.data.serializer.group.NumberSerializers;
import ac.rook.protocol.world.entity.data.serializer.group.SerializerGroup;
import ac.rook.protocol.world.entity.data.serializer.group.StateSerializers;
import ac.rook.protocol.world.entity.data.serializer.group.TextSerializers;
import ac.rook.protocol.world.entity.data.serializer.group.VariantSerializers;
import ac.rook.protocol.world.entity.data.serializer.group.WorldSerializers;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class SerializerCodecs {
    private final Map<String, SerializerCodec<?>> byName;

    public SerializerCodecs() {
        Map<String, SerializerCodec<?>> named = new HashMap<>();
        for (SerializerGroup group : List.of(
                new NumberSerializers(),
                new TextSerializers(),
                new GeometrySerializers(),
                new WorldSerializers(),
                new EntitySerializers(),
                new VariantSerializers(),
                new StateSerializers())) {
            for (SerializerCodec<?> serializer : group.serializers()) {
                if (named.put(serializer.name(), serializer) != null) {
                    throw new IllegalStateException("Duplicate serializer " + serializer.name());
                }
            }
        }

        this.byName = Map.copyOf(named);
    }

    public @Nullable SerializerCodec<?> byName(String name) {
        return byName.get(name);
    }
}
