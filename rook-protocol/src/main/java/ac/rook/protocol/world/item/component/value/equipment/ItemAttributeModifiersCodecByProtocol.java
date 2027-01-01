/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.equipment;

import ac.rook.protocol.chat.TextCodecByProtocol;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.composite.MappedCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.codec.RegistryEntryCodecByProtocol;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.entity.attribute.AttributeModifier;
import ac.rook.protocol.world.entity.attribute.AttributeModifier.Operation;
import ac.rook.protocol.world.entity.attribute.codec.AttributeModifierCodec;
import ac.rook.protocol.world.entity.equipment.EquipmentSlotGroup;

import java.util.ArrayList;
import java.util.List;

public final class ItemAttributeModifiersCodecByProtocol implements CodecByProtocol<ItemAttributeModifiers> {
    private static final List<EquipmentSlotGroup> BEFORE_1_21_5 = List.of(
            EquipmentSlotGroup.ANY,
            EquipmentSlotGroup.MAINHAND,
            EquipmentSlotGroup.OFFHAND,
            EquipmentSlotGroup.HAND,
            EquipmentSlotGroup.FEET,
            EquipmentSlotGroup.LEGS,
            EquipmentSlotGroup.CHEST,
            EquipmentSlotGroup.HEAD,
            EquipmentSlotGroup.ARMOR,
            EquipmentSlotGroup.BODY);
    private static final Codec<Operation> OPERATION = new ConstantCodec<>(
            new VarIntCodec(),
            OutOfBounds.ZERO,
            List.of(Operation.ADD_VALUE, Operation.ADD_MULTIPLIED_BASE, Operation.ADD_MULTIPLIED_TOTAL));

    private final RegistryEntryCodecByProtocol<Attribute> attribute =
            new RegistryEntryCodecByProtocol<>(Registries.ATTRIBUTE);
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();
    private final TextCodecByProtocol text = TextCodecByProtocol.ofItem();

    @Override
    public Codec<ItemAttributeModifiers> on(ProtocolIds protocol) {
        Protocol number = protocol.protocol();
        ListCodec<ItemAttributeModifiers.Entry> entries = new ListCodec<>(new AttributeEntryCodec(
                attribute.on(protocol),
                modifier(protocol),
                new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, slots(number)),
                number.isAtLeast(Release.V1_21_6) ? new DisplayCodec(text.on(protocol)) : null));
        if (number.isAtLeast(Release.V1_21_5)) {
            return new MappedCodec<>(entries, ItemAttributeModifiers::of, ItemAttributeModifiers::modifiers);
        }
        return new CompositeCodec<>(
                entries,
                ItemAttributeModifiers::modifiers,
                BoxedCodec.ofBoolean(new BooleanCodec()),
                ItemAttributeModifiers::showInTooltip,
                ItemAttributeModifiers::new);
    }

    private Codec<AttributeModifier> modifier(ProtocolIds protocol) {
        return new AttributeModifierCodec<>(
                identifier.on(protocol), AttributeModifier::id, AttributeModifier::new, OPERATION);
    }

    private static List<EquipmentSlotGroup> slots(Protocol protocol) {
        List<EquipmentSlotGroup> slots = new ArrayList<>(BEFORE_1_21_5);
        if (protocol.isAtLeast(Release.V1_21_5)) {
            slots.add(EquipmentSlotGroup.SADDLE);
        }
        return slots;
    }
}
