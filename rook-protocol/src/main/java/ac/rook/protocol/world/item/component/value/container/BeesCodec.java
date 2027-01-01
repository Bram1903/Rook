/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.container;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.collection.ListCodec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.world.entity.EntityType;
import ac.rook.protocol.world.item.component.value.data.TypedEntityData;

public final class BeesCodec implements Codec<Bees> {
    private final ListCodec<Bees.Occupant> bees;

    public BeesCodec(Codec<TypedEntityData<EntityType>> data) {
        this.bees = new ListCodec<>(new OccupantCodec(data));
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        return bees.skip(buffer, index, end);
    }

    @Override
    public Bees decode(Buffer buffer, int index) {
        return new Bees(bees.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, Bees value) {
        return bees.encode(buffer, index, value.bees());
    }

    private static final class OccupantCodec implements Codec<Bees.Occupant> {
        private static final NumberCodec TICKS = new VarIntCodec();

        private final Codec<TypedEntityData<EntityType>> data;

        private OccupantCodec(Codec<TypedEntityData<EntityType>> data) {
            this.data = data;
        }

        @Override
        public int skip(Buffer buffer, int index, int end) {
            int at = data.skip(buffer, index, end);
            at = at < 0 ? -1 : TICKS.skip(buffer, at, end);
            return at < 0 ? -1 : TICKS.skip(buffer, at, end);
        }

        @Override
        public Bees.Occupant decode(Buffer buffer, int index) {
            int ticksAt = data.skip(buffer, index, buffer.length());
            int leastAt = TICKS.skip(buffer, ticksAt, buffer.length());
            return new Bees.Occupant(data.decode(buffer, index), (int) TICKS.decode(buffer, ticksAt), (int)
                    TICKS.decode(buffer, leastAt));
        }

        @Override
        public int encode(Buffer buffer, int index, Bees.Occupant value) {
            int at = data.encode(buffer, index, value.entityData());
            at = TICKS.encode(buffer, at, value.ticksInHive());
            return TICKS.encode(buffer, at, value.minTicksInHive());
        }
    }
}
