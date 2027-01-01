/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.data.value;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.data.packed.PackedItem;
import ac.rook.protocol.world.entity.data.packed.PackedItemList;
import ac.rook.protocol.world.entity.data.packed.PackedItemsCodec;
import ac.rook.protocol.world.entity.data.packed.UndecodedRest;
import ac.rook.protocol.world.entity.data.pool.PooledDataField;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class PackedEntityData implements EntityData {
    private final EntityDataCodecs codecs;
    private final EntityType entityType;
    private final FieldValues values;
    private final NullableField<PackedItemList> field;

    public PackedEntityData(
            EntityDataCodecs codecs, EntityType entityType, FieldValues values, NullableField<PackedItemList> field) {
        this.codecs = codecs;
        this.entityType = entityType;
        this.values = values;
        this.field = field;
    }

    public EntityType entityType() {
        return entityType;
    }

    public FieldValues values() {
        return values;
    }

    @Override
    public <T extends @Nullable Object> @Nullable T get(EntityDataField<T> field) {
        ValueCodec<T> codec = codec(field);
        PooledDataField pooled = pooled(field);
        if (codec == null || pooled == null) {
            return null;
        }
        int start = sentValueStart(field, pooled);
        if (start >= 0) {
            return decode(field, codec.codec(), values.sentBuffer(), start);
        }
        PackedItem item = start == PackedItemsCodec.ABSENT ? null : listedItem(field, pooled);
        return item == null ? null : decode(field, codec.codec(), item.bytes(), item.start());
    }

    @Override
    public float getFloatOr(EntityDataField<Float> field, float fallback) {
        return Float.intBitsToFloat((int) number(field, Float.floatToRawIntBits(fallback)));
    }

    @Override
    public int getIntOr(EntityDataField<Integer> field, int fallback) {
        return (int) number(field, fallback);
    }

    private long number(EntityDataField<?> field, long absent) {
        ValueCodec<?> codec = codec(field);
        PooledDataField pooled = pooled(field);
        if (codec == null || pooled == null) {
            return absent;
        }
        NumberCodec number = Objects.requireNonNull(codec.number(), "Expected a field sent as one number");
        int start = sentValueStart(field, pooled);
        if (start >= 0) {
            return decodeNumber(field, number, values.sentBuffer(), start);
        }
        PackedItem item = start == PackedItemsCodec.ABSENT ? null : listedItem(field, pooled);
        return item == null ? absent : decodeNumber(field, number, item.bytes(), item.start());
    }

    @Override
    public boolean has(EntityDataField<?> field) {
        PooledDataField pooled = codec(field) == null ? null : pooled(field);
        if (pooled == null) {
            return false;
        }
        int sent = sentItem(pooled);
        if (sent != PackedItemsCodec.UNREADABLE) {
            return sent != PackedItemsCodec.ABSENT;
        }
        PackedItemList items = items();
        if (items.last(pooled.index()) != null) {
            return true;
        }
        requireReadable(items, field);
        return false;
    }

    // a field no entity type of the release has is passed over, as the release has nothing to say with it
    @Override
    public <T extends @Nullable Object> void set(EntityDataField<T> field, T value) {
        ValueCodec<T> codec = codec(field);
        if (codec == null) {
            return;
        }
        PooledDataField pooled = pooled(field);
        if (pooled == null) {
            throw new IllegalArgumentException(
                    "No entity data field " + field + " for " + entityType + " on " + protocol());
        }
        Buffer bytes = new Buffer();
        int length = codec.codec().encode(bytes, 0, value);
        PackedItemList items = items();
        if (items.last(pooled.index()) == null) {
            requireReadable(items, field);
        }
        int serializer = codecs.serializers().id(pooled.serializer());
        store(items.with(new PackedItem(pooled.index(), serializer, bytes, 0, length)));
    }

    @Override
    public void remove(EntityDataField<?> field) {
        PooledDataField pooled = codec(field) == null ? null : pooled(field);
        if (pooled == null) {
            return;
        }
        PackedItemList items = items();
        if (items.last(pooled.index()) == null) {
            requireReadable(items, field);
            return;
        }
        store(items.without(pooled.index()));
    }

    @SuppressWarnings("unchecked")
    private <T extends @Nullable Object> @Nullable ValueCodec<T> codec(EntityDataField<T> field) {
        ValueCodec<?> codec = codecs.fields().codec(field);
        if (codec != null && codec.type() != field.type()) {
            throw new IllegalArgumentException("Expected a " + field.type().getName() + " in entity data field " + field
                    + " on " + protocol() + " but got a " + codec.type().getName());
        }
        return (ValueCodec<T>) codec;
    }

    private @Nullable PooledDataField pooled(EntityDataField<?> field) {
        return codecs.protocol().entityData().field(entityType, field);
    }

    private Protocol protocol() {
        return codecs.protocol().protocol();
    }

    private int sentValueStart(EntityDataField<?> field, PooledDataField pooled) {
        int item = sentItem(pooled);
        if (item < 0) {
            return item;
        }
        Buffer buffer = values.sentBuffer();
        int end = values.sentEnd(this.field);
        requireSerializer(field, pooled, codecs.items().serializer(buffer, item, end));
        return codecs.items().valueStart(buffer, item, end);
    }

    private int sentItem(PooledDataField pooled) {
        if (!values.sent(field)) {
            return PackedItemsCodec.UNREADABLE;
        }
        return codecs.items().last(values.sentBuffer(), values.sentStart(field), values.sentEnd(field), pooled.index());
    }

    private @Nullable PackedItem listedItem(EntityDataField<?> field, PooledDataField pooled) {
        PackedItemList items = items();
        PackedItem item = items.last(pooled.index());
        if (item == null) {
            requireReadable(items, field);
            return null;
        }
        requireSerializer(field, pooled, item.serializer());
        return item;
    }

    private void requireSerializer(EntityDataField<?> field, PooledDataField pooled, int serializer) {
        if (serializer != codecs.serializers().id(pooled.serializer())) {
            throw new IllegalStateException("Expected a " + pooled.serializer() + " at the index of " + field
                    + " but got " + codecs.serializers().name(serializer));
        }
    }

    private static <S> @Nullable S decode(EntityDataField<?> field, NullableCodec<S> codec, Buffer bytes, int start) {
        try {
            return codec.decode(bytes, start);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Cannot read the value of " + field, exception);
        }
    }

    private static long decodeNumber(EntityDataField<?> field, NumberCodec number, Buffer bytes, int start) {
        try {
            return number.decode(bytes, start);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("Cannot read the value of " + field, exception);
        }
    }

    private PackedItemList items() {
        PackedItemList stored = values.nullableAt(field);
        return stored == null ? PackedItemList.EMPTY : stored;
    }

    private void store(PackedItemList items) {
        values.set(field, items);
    }

    private static void requireReadable(PackedItemList items, EntityDataField<?> field) {
        UndecodedRest rest = items.rest();
        if (rest != null) {
            throw new IllegalStateException("Cannot read " + field + " past " + rest.reason());
        }
    }
}
