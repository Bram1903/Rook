/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.data;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.user.ProtocolUser;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.packed.PackedItem;
import ac.rook.protocol.world.entity.data.packed.PackedItemList;
import ac.rook.protocol.world.entity.data.serializer.ProtocolSerializers;
import ac.rook.protocol.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.function.IntUnaryOperator;
import java.util.function.UnaryOperator;

public final class SetEntityData extends EntityPacket {
    private static final NullableField<PackedItemList> ENTITY_DATA = new NullableField<>(1);

    private final EntityDataOfPacket data = new EntityDataOfPacket();
    private @Nullable ProtocolUser user;
    private @Nullable EntityType copiedType;

    public SetEntityData(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ENTITY_ID.asVarInt(), new EntityDataFieldCodecByProtocol(ENTITY_DATA));
    }

    @Override
    public void writeInto(FieldValues written) {
        if (values.objectOrNull(ENTITY_DATA.index()) instanceof PackedItemList sent
                && values.fieldCodec(ENTITY_DATA) instanceof EntityDataFieldCodec from
                && written.fieldCodec(ENTITY_DATA) instanceof EntityDataFieldCodec to) {
            written.set(ENTITY_DATA, from.codecs().sentTo(to.codecs(), sent));
        }
    }

    // a connection's packet gets the type from its user, and a packet Rook made is read on any thread and holds it
    public void user(ProtocolUser user) {
        this.user = user;
    }

    public void entityTypeOf(ProtocolUser user) {
        copiedType = user.entityType(entityId());
    }

    public EntityData entityData() {
        return entityDataOf(entityType());
    }

    public EntityData entityData(EntityType entityType) {
        return entityDataOf(entityType);
    }

    public IntList indexes() {
        PackedItemList items = values.nullableAt(ENTITY_DATA);
        return items == null
                ? IntList.of()
                : IntList.of(items.items().stream().mapToInt(PackedItem::index).toArray());
    }

    private @Nullable EntityType entityType() {
        ProtocolUser owner = user;
        return owner == null ? copiedType : owner.entityType(entityId());
    }

    private EntityData entityDataOf(@Nullable EntityType entityType) {
        return !values.created()
                ? data.of(values, ENTITY_DATA, entityType)
                : data.ofCreated(values, ENTITY_DATA, entityType);
    }

    // every stack the data holds, whatever the entity. True where one changed
    @SuppressWarnings("unchecked")
    public boolean mapStacks(UnaryOperator<ItemStack> stacks) {
        PackedItemList items = values.nullableAt(ENTITY_DATA);
        if (items == null || !(values.fieldCodec(ENTITY_DATA) instanceof EntityDataFieldCodec codec)) {
            return false;
        }
        ProtocolSerializers serializers = codec.codecs().serializers();
        PackedItemList mapped = items;
        for (PackedItem item : items.items()) {
            NullableCodec<?> serializer = serializers.codec(item.serializer());
            if (serializer == null || serializers.type(item.serializer()) != ItemStack.class) {
                continue;
            }
            NullableCodec<ItemStack> stackCodec = (NullableCodec<ItemStack>) serializer;
            ItemStack stack = stackCodec.decode(item.bytes(), item.start());
            ItemStack changed = stack == null ? null : stacks.apply(stack);
            if (changed != null && !changed.equals(stack)) {
                Buffer bytes = new Buffer();
                int length = stackCodec.encode(bytes, 0, changed);
                mapped = mapped.with(new PackedItem(item.index(), item.serializer(), bytes, 0, length));
            }
        }
        if (mapped != items) {
            values.set(ENTITY_DATA, mapped);
        }
        return mapped != items;
    }

    public void mapEntityIds(EntityType entityType, IntUnaryOperator ids) {
        EntityIdMapper mapper = new EntityIdMapper(values, ids);
        mapper.map(entityData(entityType));
        mapper.map(ENTITY_ID);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(entityData());
        super.mapIds(ids);
    }
}
