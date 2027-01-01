/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.entity.attribute.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.floating.DoubleCodec;
import ac.rook.protocol.packet.play.clientbound.entity.data.UpdateAttributes.AttributeSnapshot;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;

import java.util.List;

final class AttributeSnapshotCodec implements Codec<AttributeSnapshot> {
    private static final NumberCodec BASE = new DoubleCodec();

    private final Codec<Attribute> attribute;
    private final Codec<List<AttributeModifier>> modifiers;

    AttributeSnapshotCodec(Codec<Attribute> attribute, Codec<AttributeModifier> modifier) {
        this.attribute = attribute;
        this.modifiers = new ListCodec<>(modifier);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = attribute.skip(buffer, index, end);
        at = at < 0 ? -1 : BASE.skip(buffer, at, end);
        return at < 0 ? -1 : modifiers.skip(buffer, at, end);
    }

    Attribute attribute(Buffer buffer, int index) {
        return attribute.decode(buffer, index);
    }

    @Override
    public AttributeSnapshot decode(Buffer buffer, int index) {
        int base = attribute.skip(buffer, index, buffer.length());
        int modifiersAt = BASE.skip(buffer, base, buffer.length());
        return new AttributeSnapshot(
                attribute.decode(buffer, index),
                Double.longBitsToDouble(BASE.decode(buffer, base)),
                modifiers.decode(buffer, modifiersAt));
    }

    @Override
    public int encode(Buffer buffer, int index, AttributeSnapshot value) {
        int at = attribute.encode(buffer, index, value.attribute());
        at = BASE.encode(buffer, at, Double.doubleToRawLongBits(value.base()));
        return modifiers.encode(buffer, at, value.modifiers());
    }
}
