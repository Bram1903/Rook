/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.chunk.heightmap;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class HeightmapMapCodec implements Codec<Map<HeightmapType, long[]>> {
    private static final NumberCodec VAR_INT = new VarIntCodec();

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long count = VAR_INT.decode(buffer, index);
        if (count < 0 || count > end - at) {
            return -1;
        }
        for (long entry = 0; entry < count && at >= 0; entry++) {
            at = VAR_INT.skip(buffer, at, end);
            if (at >= 0) {
                at = skipLongs(buffer, at, end);
            }
        }
        return at;
    }

    private static int skipLongs(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long count = VAR_INT.decode(buffer, index);
        return count < 0 || count > (end - at) / Long.BYTES ? -1 : at + (int) count * Long.BYTES;
    }

    @Override
    public Map<HeightmapType, long[]> decode(Buffer buffer, int index) {
        int count = (int) VAR_INT.decode(buffer, index);
        int at = VAR_INT.skip(buffer, index, buffer.length());
        Map<HeightmapType, long[]> heightmaps = new LinkedHashMap<>();
        for (int entry = 0; entry < count; entry++) {
            HeightmapType type = HeightmapType.byId((int) VAR_INT.decode(buffer, at));
            at = VAR_INT.skip(buffer, at, buffer.length());
            long[] longs = new long[(int) VAR_INT.decode(buffer, at)];
            at = VAR_INT.skip(buffer, at, buffer.length());
            for (int read = 0; read < longs.length; read++) {
                longs[read] = buffer.longAt(at);
                at += Long.BYTES;
            }
            heightmaps.put(type, longs);
        }
        return Collections.unmodifiableMap(heightmaps);
    }

    @Override
    public int encode(Buffer buffer, int index, Map<HeightmapType, long[]> value) {
        int at = VAR_INT.encode(buffer, index, value.size());
        for (Map.Entry<HeightmapType, long[]> entry : value.entrySet()) {
            at = VAR_INT.encode(buffer, at, entry.getKey().ordinal());
            at = VAR_INT.encode(buffer, at, entry.getValue().length);
            for (long next : entry.getValue()) {
                buffer.putLong(at, next);
                at += Long.BYTES;
            }
        }
        return at;
    }
}
