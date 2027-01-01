/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.data;

import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.object.ObjectFieldCodec;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.play.clientbound.entity.EntityPacket;
import ac.rook.protocol.registry.Identifier;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;
import ac.rook.protocol.world.entity.attribute.codec.AttributesCodec;
import ac.rook.protocol.world.entity.attribute.codec.AttributesCodecByProtocol;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class UpdateAttributes extends EntityPacket {
    private static final ObjectField<List<AttributeSnapshot>> ATTRIBUTES = new ObjectField<>(1);

    public UpdateAttributes(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, ENTITY_ID.asVarInt(), ATTRIBUTES.as(new AttributesCodecByProtocol()));
    }

    public List<AttributeSnapshot> attributes() {
        return values.objectAt(ATTRIBUTES);
    }

    // only the snapshots of these, which decodes the modifiers of no other
    public List<AttributeSnapshot> attributes(Set<Attribute> of) {
        if (values.sent(ATTRIBUTES)
                && values.fieldCodec(ATTRIBUTES) instanceof ObjectFieldCodec<?>(var _, AttributesCodec codec)) {
            return codec.decode(values.sentBuffer(), values.sentStart(ATTRIBUTES), of);
        }
        List<AttributeSnapshot> found = new ArrayList<>(attributes());
        found.removeIf(snapshot -> !of.contains(snapshot.attribute()));
        return found;
    }

    public void attributes(List<AttributeSnapshot> attributes) {
        values.set(ATTRIBUTES, List.copyOf(attributes));
    }

    public record AttributeSnapshot(Attribute attribute, double base, List<AttributeModifier> modifiers) {
        public AttributeSnapshot {
            modifiers = List.copyOf(modifiers);
        }

        public static AttributeSnapshot of(Attribute attribute, double base) {
            return new AttributeSnapshot(attribute, base, List.of());
        }

        public AttributeSnapshot withModifiers(List<AttributeModifier> modifiers) {
            return new AttributeSnapshot(attribute, base, modifiers);
        }

        public AttributeSnapshot without(Identifier modifier) {
            for (int index = 0; index < modifiers.size(); index++) {
                if (modifiers.get(index).id().equals(modifier)) {
                    List<AttributeModifier> others = new ArrayList<>(modifiers);
                    others.remove(index);
                    return withModifiers(others);
                }
            }
            return this;
        }
    }
}
