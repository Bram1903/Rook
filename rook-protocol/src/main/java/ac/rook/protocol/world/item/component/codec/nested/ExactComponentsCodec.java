/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.codec.nested;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.ProtocolComponents;
import ac.rook.protocol.world.item.component.ResolvedComponent;
import ac.rook.protocol.world.item.component.predicate.DataComponentExactPredicate;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ExactComponentsCodec implements Codec<DataComponentExactPredicate> {
    private static final NumberCodec VAR_INT = new VarIntCodec();

    private final ProtocolComponents components;

    public ExactComponentsCodec(ProtocolComponents components) {
        this.components = components;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        if (at < 0 || VAR_INT.decode(buffer, index) < 0) {
            return -1;
        }
        long count = VAR_INT.decode(buffer, index);
        for (long read = 0; read < count && at >= 0; read++) {
            int valueAt = VAR_INT.skip(buffer, at, end);
            ResolvedComponent<?> component = valueAt < 0 ? null : component(buffer, at);
            at = component == null ? -1 : component.codec().skip(buffer, valueAt, end);
        }
        return at;
    }

    @Override
    public DataComponentExactPredicate decode(Buffer buffer, int index) {
        int end = buffer.length();
        long count = VAR_INT.decode(buffer, index);
        int at = VAR_INT.skip(buffer, index, end);
        Map<DataComponentType<?>, Object> expected = new LinkedHashMap<>();
        for (long read = 0; read < count; read++) {
            ResolvedComponent<?> component = component(buffer, at);
            if (component == null) {
                throw new IllegalStateException("Cannot read a component before it is checked");
            }
            int valueAt = VAR_INT.skip(buffer, at, end);
            expected.put(component.type(), component.codec().decode(buffer, valueAt));
            at = component.codec().skip(buffer, valueAt, end);
        }
        return DataComponentExactPredicate.of(expected);
    }

    @Override
    public int encode(Buffer buffer, int index, DataComponentExactPredicate value) {
        int at = VAR_INT.encode(buffer, index, value.components().size());
        for (DataComponentType<?> type : value.components()) {
            at = encodeOne(buffer, at, type, value);
        }
        return at;
    }

    private @Nullable ResolvedComponent<?> component(Buffer buffer, int index) {
        long id = VAR_INT.decode(buffer, index);
        return id < 0 || id > Integer.MAX_VALUE ? null : components.byId((int) id);
    }

    private <T> int encodeOne(Buffer buffer, int index, DataComponentType<T> type, DataComponentExactPredicate value) {
        ResolvedComponent<T> component = components.of(type);
        T expected = value.get(type);
        if (component == null || expected == null) {
            throw new IllegalArgumentException("Unknown component " + type + " in this release");
        }
        return component.codec().encode(buffer, VAR_INT.encode(buffer, index, component.id()), expected);
    }
}
