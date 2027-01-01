/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.data.ProtocolTable;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.world.item.component.DataComponentType;
import org.jspecify.annotations.Nullable;

public final class ComponentTypeCodec implements Codec<DataComponentType<?>> {
    private static final NumberCodec ID = new VarIntCodec();

    private final ComponentCodecs codecs;
    private final ProtocolTable ids;

    public ComponentTypeCodec(ComponentCodecs codecs, ProtocolTable ids) {
        this.codecs = codecs;
        this.ids = ids;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int next = ID.skip(buffer, index, end);
        return next < 0 || type(buffer, index) == null ? -1 : next;
    }

    @Override
    public DataComponentType<?> decode(Buffer buffer, int index) {
        DataComponentType<?> type = type(buffer, index);
        if (type == null) {
            throw new IllegalStateException("Cannot read a component type before it is checked");
        }
        return type;
    }

    @Override
    public int encode(Buffer buffer, int index, DataComponentType<?> value) {
        int id = ids.idOf(value.identifier().path());
        if (id < 0 || !value.identifier().namespace().equals(Identifier.DEFAULT_NAMESPACE)) {
            throw new IllegalArgumentException("Unknown component " + value + " in this release");
        }
        return ID.encode(buffer, index, id);
    }

    private @Nullable DataComponentType<?> type(Buffer buffer, int index) {
        long id = ID.decode(buffer, index);
        String name = id < 0 || id > Integer.MAX_VALUE ? null : ids.name((int) id);
        ComponentCodec<?> component = name == null ? null : codecs.of(Identifier.parse(name));
        return component == null ? null : component.type();
    }
}
