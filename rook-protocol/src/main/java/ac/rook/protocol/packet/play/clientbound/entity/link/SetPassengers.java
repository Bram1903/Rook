/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.entity.link;

import ac.rook.protocol.codec.collection.IntList;
import ac.rook.protocol.codec.collection.IntListCodec;
import ac.rook.protocol.codec.field.IntField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.codec.CodecsByRelease;
import ac.rook.protocol.packet.codec.EntityIdMapper;
import ac.rook.protocol.release.Release;

public final class SetPassengers extends ClientboundPacket {
    private static final IntField VEHICLE = new IntField(0);
    private static final ObjectField<IntList> PASSENGERS = new ObjectField<>(1);

    public SetPassengers(FieldValues values) {
        super(values);
    }

    @Override
    public void codecs(CodecsByRelease codecs) {
        codecs.from(Release.V1_21_4, VEHICLE.asVarInt(), PASSENGERS.as(new IntListCodec()));
    }

    public int vehicle() {
        return values.intAt(VEHICLE);
    }

    public void vehicle(int vehicle) {
        values.set(VEHICLE, vehicle);
    }

    public IntList passengers() {
        return values.objectAt(PASSENGERS);
    }

    public void passengers(IntList passengers) {
        values.set(PASSENGERS, passengers);
    }

    @Override
    protected void mapIds(EntityIdMapper ids) {
        ids.map(VEHICLE);
        ids.map(PASSENGERS);
    }
}
