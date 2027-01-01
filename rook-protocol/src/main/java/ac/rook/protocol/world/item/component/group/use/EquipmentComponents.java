/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.group.use;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.ProtocolIds;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.composite.CompositeCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.number.BooleanCodec;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.optional.NullableCodec;
import ac.rook.protocol.codec.optional.OptionalValueCodec;
import ac.rook.protocol.codec.optional.RequiredCodec;
import ac.rook.protocol.codec.string.IdentifierCodecByProtocol;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.registry.holder.HolderSetCodecByProtocol;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.entity.equipment.EquipmentSlot;
import ac.rook.protocol.world.item.component.DataComponentType;
import ac.rook.protocol.world.item.component.StackParts;
import ac.rook.protocol.world.item.component.codec.ComponentCodec;
import ac.rook.protocol.world.item.component.group.ComponentGroup;
import ac.rook.protocol.world.item.component.value.equipment.EquippableCodec;
import ac.rook.protocol.world.item.component.value.equipment.ItemAttributeModifiersCodecByProtocol;
import ac.rook.protocol.world.item.component.value.text.TooltipDisplay;
import ac.rook.protocol.world.sound.SoundEvent;
import ac.rook.protocol.world.sound.SoundEventCodecByProtocol;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

public final class EquipmentComponents implements ComponentGroup {
    private static final List<EquipmentSlot> BEFORE_1_21_5 = List.of(
            EquipmentSlot.MAINHAND,
            EquipmentSlot.FEET,
            EquipmentSlot.LEGS,
            EquipmentSlot.CHEST,
            EquipmentSlot.HEAD,
            EquipmentSlot.OFFHAND,
            EquipmentSlot.BODY);

    private final SoundEventCodecByProtocol sound = new SoundEventCodecByProtocol();
    private final IdentifierCodecByProtocol identifier = new IdentifierCodecByProtocol();

    @Override
    public List<ComponentCodec<?>> components() {
        return List.of(
                new ComponentCodec<>(
                        DataComponentType.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiersCodecByProtocol(), null),
                new ComponentCodec<>(
                        DataComponentType.EQUIPPABLE,
                        protocol -> {
                            Protocol number = protocol.protocol();
                            return new EquippableCodec(
                                    new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, slots(number)),
                                    sound(protocol),
                                    identifier.on(protocol),
                                    new HolderSetCodecByProtocol<>(Registries.ENTITY_TYPE).on(protocol),
                                    new EquippableCodec.Parts(
                                            number.isAtLeast(Release.V1_21_5), number.isAtLeast(Release.V1_21_6)));
                        },
                        null),
                new ComponentCodec<>(
                        DataComponentType.TOOLTIP_DISPLAY,
                        (protocol, parts) -> protocol.protocol().isBefore(Release.V26_4)
                                ? shownAndHidden(parts)
                                : new CompositeCodec<>(
                                        BoxedCodec.ofBoolean(new BooleanCodec()),
                                        TooltipDisplay::splitLines,
                                        shownAndHidden(parts),
                                        display -> display,
                                        (split, display) -> display.withSplitLines(split)),
                        false,
                        null));
    }

    private static Codec<TooltipDisplay> shownAndHidden(StackParts parts) {
        return new CompositeCodec<>(
                BoxedCodec.ofBoolean(new BooleanCodec()),
                TooltipDisplay::hideTooltip,
                new ListCodec<>(parts.componentType()),
                display -> List.copyOf(display.hiddenComponents()),
                (hidden, components) -> new TooltipDisplay(false, hidden, new LinkedHashSet<>(components)));
    }

    // from 26.4 a sound may be left out, so it plays none
    private NullableCodec<SoundEvent> sound(ProtocolIds protocol) {
        Codec<SoundEvent> sent = sound.on(protocol);
        return protocol.protocol().isBefore(Release.V26_4) ? new RequiredCodec<>(sent) : new OptionalValueCodec<>(sent);
    }

    private static List<EquipmentSlot> slots(Protocol protocol) {
        List<EquipmentSlot> slots = new ArrayList<>(BEFORE_1_21_5);
        if (protocol.isAtLeast(Release.V1_21_5)) {
            slots.add(EquipmentSlot.SADDLE);
        }
        return slots;
    }
}
