/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.predicate.component;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.Presence;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.Tag;
import ac.rook.protocol.nbt.tag.TagType;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.predicate.DataComponentPredicateType;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class PartialPredicatesCodec implements Codec<PartialPredicates> {
    private static final NumberCodec COUNT = new VarIntCodec();
    private static final Presence BY_PREDICATE_TYPE = new Presence();
    private static final int MOST = 64;
    private static final CompoundTag ANY_VALUE = CompoundTag.builder().build();

    private final Codec<DataComponentPredicateType> type;
    private final @Nullable Codec<DataComponentType<?>> anyValue;
    private final Codec<Tag> predicate;

    // from 1.21.11 a flag says whether a kind of test follows or a component with any value
    public PartialPredicatesCodec(
            Codec<DataComponentPredicateType> type,
            @Nullable Codec<DataComponentType<?>> anyValue,
            Codec<Tag> predicate) {
        this.type = type;
        this.anyValue = anyValue;
        this.predicate = predicate;
    }

    // vanilla gathers the tests into a map and fails on one kind of test twice
    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = COUNT.skip(buffer, index, end);
        long count = at < 0 ? -1 : COUNT.decode(buffer, index);
        if (count < 0 || count > MOST) {
            return -1;
        }
        Set<DataComponentPredicateType> seen = new HashSet<>();
        for (long read = 0; read < count && at >= 0; read++) {
            Codec<DataComponentType<?>> component = anyValue;
            if (component != null && end - at < Byte.BYTES) {
                return -1;
            }
            if (component != null && !BY_PREDICATE_TYPE.present(buffer, at)) {
                int tagAt = component.skip(buffer, at + Byte.BYTES, end);
                boolean compound = tagAt >= 0 && tagAt < end && buffer.byteAt(tagAt) == TagType.COMPOUND.id();
                at = compound ? predicate.skip(buffer, tagAt, end) : -1;
                continue;
            }
            int typeAt = anyValue == null ? at : at + Byte.BYTES;
            int tagAt = type.skip(buffer, typeAt, end);
            at = tagAt < 0 || !seen.add(type.decode(buffer, typeAt)) ? -1 : predicate.skip(buffer, tagAt, end);
        }
        return at;
    }

    @Override
    public PartialPredicates decode(Buffer buffer, int index) {
        int end = buffer.length();
        long count = COUNT.decode(buffer, index);
        int at = COUNT.skip(buffer, index, end);
        Map<DataComponentPredicateType, Tag> partial = new LinkedHashMap<>();
        Set<DataComponentType<?>> any = new LinkedHashSet<>();
        for (long read = 0; read < count; read++) {
            Codec<DataComponentType<?>> component = anyValue;
            if (component != null && !BY_PREDICATE_TYPE.present(buffer, at)) {
                any.add(component.decode(buffer, at + Byte.BYTES));
                at = predicate.skip(buffer, component.skip(buffer, at + Byte.BYTES, end), end);
                continue;
            }
            int typeAt = anyValue == null ? at : at + Byte.BYTES;
            int tagAt = type.skip(buffer, typeAt, end);
            partial.put(type.decode(buffer, typeAt), predicate.decode(buffer, tagAt));
            at = predicate.skip(buffer, tagAt, end);
        }
        return new PartialPredicates(partial, any);
    }

    @Override
    public int encode(Buffer buffer, int index, PartialPredicates value) {
        int count = value.partial().size()
                + (anyValue == null ? 0 : value.anyValue().size());
        if (count > MOST) {
            throw new IllegalArgumentException("Expected at most " + MOST + " component tests but got " + count);
        }
        int at = COUNT.encode(buffer, index, count);
        for (Map.Entry<DataComponentPredicateType, Tag> entry : value.partial().entrySet()) {
            at = anyValue == null ? at : BY_PREDICATE_TYPE.encode(buffer, at, true);
            at = predicate.encode(buffer, type.encode(buffer, at, entry.getKey()), entry.getValue());
        }
        Codec<DataComponentType<?>> types = anyValue;
        if (types != null) {
            for (DataComponentType<?> component : value.anyValue()) {
                at = types.encode(buffer, BY_PREDICATE_TYPE.encode(buffer, at, false), component);
                at = predicate.encode(buffer, at, ANY_VALUE);
            }
        }
        return at;
    }
}
