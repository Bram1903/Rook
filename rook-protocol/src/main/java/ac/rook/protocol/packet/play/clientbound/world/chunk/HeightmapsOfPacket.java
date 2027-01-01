/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.packet.play.clientbound.world.chunk;

import ac.rook.protocol.codec.field.NullableField;
import ac.rook.protocol.codec.field.ObjectField;
import ac.rook.protocol.codec.field.values.FieldValues;
import ac.rook.protocol.nbt.tag.CompoundTag;
import ac.rook.protocol.nbt.tag.LongArrayTag;
import ac.rook.protocol.world.level.chunk.heightmap.HeightmapType;

import java.util.Map;

public final class HeightmapsOfPacket {

    private final NullableField<CompoundTag> compound;
    private final ObjectField<Map<HeightmapType, long[]>> map;

    public HeightmapsOfPacket(NullableField<CompoundTag> compound, ObjectField<Map<HeightmapType, long[]>> map) {
        this.compound = compound;
        this.map = map;
    }

    public void set(FieldValues values, Map<HeightmapType, long[]> heightmaps) {
        if (values.accepts(map)) {
            values.set(map, heightmaps);
        }
        if (values.accepts(compound)) {
            CompoundTag.Builder tag = CompoundTag.builder();
            heightmaps.forEach((type, longs) -> tag.put(type.name(), LongArrayTag.of(longs)));
            values.set(compound, tag.build());
        }
    }
}
