/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.equipment;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.registry.holder.HolderSet;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.sound.SoundEvent;

public final class EquippableCodec implements Codec<Equippable> {
    private static final NumberCodec FLAG = new BooleanCodec();

    private final Codec<EquipmentSlot> slot;
    private final NullableCodec<SoundEvent> sound;
    private final NullableCodec<Identifier> identifier;
    private final NullableCodec<HolderSet<EntityType>> entities;
    private final Parts parts;

    public EquippableCodec(
            Codec<EquipmentSlot> slot,
            NullableCodec<SoundEvent> sound,
            Codec<Identifier> identifier,
            Codec<HolderSet<EntityType>> entities,
            Parts parts) {
        this.slot = slot;
        this.sound = sound;
        this.identifier = new OptionalValueCodec<>(identifier);
        this.entities = new OptionalValueCodec<>(entities);
        this.parts = parts;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = slot.skip(buffer, index, end);
        at = at < 0 ? -1 : sound.skip(buffer, at, end);
        at = at < 0 ? -1 : identifier.skip(buffer, at, end);
        at = at < 0 ? -1 : identifier.skip(buffer, at, end);
        at = at < 0 ? -1 : entities.skip(buffer, at, end);
        int flags = parts.flags();
        if (at < 0 || end - at < flags) {
            return -1;
        }
        at += flags;
        return parts.shearing() ? sound.skip(buffer, at, end) : at;
    }

    @Override
    public Equippable decode(Buffer buffer, int index) {
        int soundAt = slot.skip(buffer, index, buffer.length());
        int assetAt = sound.skip(buffer, soundAt, buffer.length());
        int overlayAt = identifier.skip(buffer, assetAt, buffer.length());
        int entitiesAt = identifier.skip(buffer, overlayAt, buffer.length());
        int at = entities.skip(buffer, entitiesAt, buffer.length());
        Equippable equippable = new Equippable(
                slot.decode(buffer, index),
                sound.decode(buffer, soundAt),
                identifier.decode(buffer, assetAt),
                identifier.decode(buffer, overlayAt),
                entities.decode(buffer, entitiesAt),
                flag(buffer, at),
                flag(buffer, at + 1),
                flag(buffer, at + 2),
                false,
                false,
                SoundEvent.ITEM_SHEARS_SNIP);
        if (parts.equipOnInteract()) {
            equippable = equippable.withEquipOnInteract(flag(buffer, at + 3));
        }
        if (parts.shearing()) {
            int shearingAt = at + parts.flags();
            equippable = equippable
                    .withCanBeSheared(flag(buffer, shearingAt - 1))
                    .withShearingSound(sound.decode(buffer, shearingAt));
        }
        return equippable;
    }

    private static boolean flag(Buffer buffer, int index) {
        return FLAG.decode(buffer, index) != 0;
    }

    @Override
    public int encode(Buffer buffer, int index, Equippable value) {
        int at = slot.encode(buffer, index, value.slot());
        at = sound.encode(buffer, at, value.equipSound());
        at = identifier.encode(buffer, at, value.assetId());
        at = identifier.encode(buffer, at, value.cameraOverlay());
        at = entities.encode(buffer, at, value.allowedEntities());
        at = FLAG.encode(buffer, at, value.dispensable() ? 1 : 0);
        at = FLAG.encode(buffer, at, value.swappable() ? 1 : 0);
        at = FLAG.encode(buffer, at, value.damageOnHurt() ? 1 : 0);
        if (parts.equipOnInteract()) {
            at = FLAG.encode(buffer, at, value.equipOnInteract() ? 1 : 0);
        }
        if (parts.shearing()) {
            at = FLAG.encode(buffer, at, value.canBeSheared() ? 1 : 0);
            at = sound.encode(buffer, at, value.shearingSound());
        }
        return at;
    }

    // 1.21.5 adds whether it is put on by use, and 1.21.6 whether shears take it off with their sound
    public record Parts(boolean equipOnInteract, boolean shearing) {

        int flags() {
            return 3 + (equipOnInteract ? 1 : 0) + (shearing ? 1 : 0);
        }
    }
}
