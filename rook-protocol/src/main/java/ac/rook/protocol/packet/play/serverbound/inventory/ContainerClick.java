/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.serverbound.inventory;

import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.CodecByProtocol;
import ac.rook.protocol.codec.collection.MapCodec;
import ac.rook.protocol.codec.constant.ConstantCodec;
import ac.rook.protocol.codec.constant.OutOfBounds;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.codec.FieldCodec;
import ac.rook.protocol.codec.field.codec.FieldCodecByProtocol;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.codec.number.BoxedCodec;
import ac.rook.protocol.codec.number.signed.ShortCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.codec.ItemStackCodecs;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ContainerClick extends ServerboundPacket {
    private static final List<ContainerInput> INPUTS = List.of(
            ContainerInput.PICKUP,
            ContainerInput.QUICK_MOVE,
            ContainerInput.SWAP,
            ContainerInput.CLONE,
            ContainerInput.THROW,
            ContainerInput.QUICK_CRAFT,
            ContainerInput.PICKUP_ALL);
    private static final Codec<Integer> SLOT_KEY = BoxedCodec.ofInt(new ShortCodec());
    private static final int MAX_CHANGED_SLOTS = 128;

    private static final IntField CONTAINER_ID = new IntField(0);
    private static final IntField STATE_ID = new IntField(1);
    private static final IntField SLOT = new IntField(2);
    private static final IntField BUTTON = new IntField(3);
    private static final NullableField<ContainerInput> CONTAINER_INPUT = new NullableField<>(5);
    private static final ObjectField<Map<Integer, HashedStack>> CHANGED_SLOTS = new ObjectField<>(6);
    private static final ObjectField<HashedStack> CARRIED_ITEM = new ObjectField<>(7);

    public ContainerClick(FieldValues values) {
        super(values);
    }

    // a kind it does not know fails 1.21.4 and is a pickup from 1.21.5
    @Override
    public void codecs(CodecsByRelease codecs) {
        ItemStackCodecs stacks = new ItemStackCodecs();
        CodecByProtocol<HashedStack> whole = stacks.whole();
        CodecByProtocol<HashedStack> hashed = stacks.hashed();
        FieldCodec stateId = STATE_ID.asVarInt();
        FieldCodec slot = SLOT.asShort();
        FieldCodec button = BUTTON.asByte();
        FieldCodec rejected = CONTAINER_INPUT.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.REJECT, INPUTS));
        FieldCodec pickup = CONTAINER_INPUT.as(new ConstantCodec<>(new VarIntCodec(), OutOfBounds.ZERO, INPUTS));
        FieldCodecByProtocol changed = changedSlots(whole, MAX_CHANGED_SLOTS);
        FieldCodecByProtocol changedHashes = changedSlots(hashed, MAX_CHANGED_SLOTS);
        FieldCodecByProtocol carried = CARRIED_ITEM.as(whole);
        FieldCodecByProtocol carriedHashes = CARRIED_ITEM.as(hashed);
        FieldCodec varIntContainerId = CONTAINER_ID.asVarInt();
        codecs.from(Release.V1_21_4, varIntContainerId, stateId, slot, button, rejected, changed, carried);
        codecs.from(Release.V1_21_5, varIntContainerId, stateId, slot, button, pickup, changedHashes, carriedHashes);
    }

    private static FieldCodecByProtocol changedSlots(CodecByProtocol<HashedStack> stacks, int max) {
        return CHANGED_SLOTS.as(protocol -> new MapCodec<>(SLOT_KEY, stacks.on(protocol), max));
    }

    public int containerId() {
        return values.intAt(CONTAINER_ID);
    }

    public void containerId(int containerId) {
        values.set(CONTAINER_ID, containerId);
    }

    public int stateId() {
        return values.intAt(STATE_ID);
    }

    public void stateId(int stateId) {
        values.set(STATE_ID, stateId);
    }

    public int slot() {
        return values.intAt(SLOT);
    }

    public void slot(int slot) {
        values.set(SLOT, slot);
    }

    public int button() {
        return values.intAt(BUTTON);
    }

    public void button(int button) {
        values.set(BUTTON, button);
    }

    public @Nullable ContainerInput containerInput() {
        return values.nullableAt(CONTAINER_INPUT);
    }

    public void containerInput(ContainerInput containerInput) {
        values.set(CONTAINER_INPUT, containerInput);
    }

    public Map<Integer, HashedStack> changedSlots() {
        return values.objectAt(CHANGED_SLOTS);
    }

    public void changedSlots(Map<Integer, HashedStack> changedSlots) {
        values.set(CHANGED_SLOTS, Collections.unmodifiableMap(new LinkedHashMap<>(changedSlots)));
    }

    public HashedStack carriedItem() {
        return values.objectAt(CARRIED_ITEM);
    }

    public void carriedItem(HashedStack carriedItem) {
        values.set(CARRIED_ITEM, carriedItem);
    }
}
