/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.codec;

import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.world.entity.data.EntityData;
import ac.rook.protocol.world.entity.data.EntityDataField;
import ac.rook.protocol.world.entity.data.field.animal.Frog;
import ac.rook.protocol.world.entity.data.field.monster.Guardian;
import ac.rook.protocol.world.entity.data.field.monster.WitherBoss;
import ac.rook.protocol.world.entity.data.field.projectile.FireworkRocketEntity;
import ac.rook.protocol.world.entity.data.field.projectile.FishingHook;
import ac.rook.protocol.world.level.gameevent.EntityPositionSource;
import ac.rook.protocol.world.level.gameevent.PositionSource;

import java.util.List;
import java.util.function.IntUnaryOperator;

public final class EntityIdMapper {
    // vanilla counts entities from 1, and names none by either of these
    private static final int NONE = 0;
    private static final int NONE_BELOW = -1;

    private static final List<EntityDataField<Integer>> TARGETS = List.of(
            WitherBoss.TARGET_A,
            WitherBoss.TARGET_B,
            WitherBoss.TARGET_C,
            Guardian.ATTACK_TARGET,
            FireworkRocketEntity.ATTACHED_TO_TARGET,
            Frog.TONGUE_TARGET);

    private final FieldValues values;
    private final IntUnaryOperator ids;

    public EntityIdMapper(FieldValues values, IntUnaryOperator ids) {
        this.values = values;
        this.ids = ids;
    }

    public void map(IntField field) {
        if (!values.has(field)) {
            return;
        }
        int id = values.intAt(field);
        int mapped = ids.applyAsInt(id);
        if (mapped != id) {
            values.set(field, mapped);
        }
    }

    public void mapOptional(IntField field) {
        if (values.has(field) && !none(values.intAt(field))) {
            map(field);
        }
    }

    public void mapOptional(NullableField<Integer> field) {
        Integer id = values.nullableAt(field);
        if (id == null) {
            return;
        }
        int mapped = mapOptional(id);
        if (mapped != id) {
            values.set(field, mapped);
        }
    }

    public int mapOptional(int id) {
        return none(id) ? id : ids.applyAsInt(id);
    }

    public void map(ObjectField<IntList> field) {
        IntList sent = values.objectAt(field);
        int[] mapped = new int[sent.size()];
        boolean changed = false;
        for (int index = 0; index < mapped.length; index++) {
            mapped[index] = ids.applyAsInt(sent.get(index));
            changed |= mapped[index] != sent.get(index);
        }
        if (changed) {
            values.set(field, IntList.of(mapped));
        }
    }

    public PositionSource map(PositionSource source) {
        if (!(source instanceof EntityPositionSource entity)) {
            return source;
        }
        int mapped = ids.applyAsInt(entity.entityId());
        return mapped == entity.entityId() ? source : entity.withEntityId(mapped);
    }

    public void map(EntityData data) {
        for (EntityDataField<Integer> target : TARGETS) {
            Integer id = data.get(target);
            if (id != null && mapOptional(id) != id) {
                data.set(target, mapOptional(id));
            }
        }
        Integer hooked = data.get(FishingHook.HOOKED_ENTITY);
        if (hooked != null && hooked != NONE) {
            int mapped = ids.applyAsInt(hooked - 1) + 1;
            if (mapped != hooked) {
                data.set(FishingHook.HOOKED_ENTITY, mapped);
            }
        }
    }

    private static boolean none(int id) {
        return id == NONE || id == NONE_BELOW;
    }
}
