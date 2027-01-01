/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.level.light;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.ByteSpan;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;

public final class LightDataCodec implements Codec<LightData> {

    private static final NumberCodec VAR_INT = new VarIntCodec();
    private static final int MASKS = 4;
    private static final int LISTS = 2;
    private static final int LAYER_BYTES = 2048;

    private final int wordBytes;

    private LightDataCodec(int wordBytes) {
        this.wordBytes = wordBytes;
    }

    public static LightDataCodec of(Protocol protocol) {
        return new LightDataCodec(protocol.isAtLeast(Release.V26_3) ? Byte.BYTES : Long.BYTES);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = index;
        for (int mask = 0; mask < MASKS && at >= 0; mask++) {
            at = skipArray(buffer, at, end, wordBytes, Integer.MAX_VALUE);
        }
        for (int list = 0; list < LISTS && at >= 0; list++) {
            at = skipLayers(buffer, at, end);
        }
        return at;
    }

    private static int skipLayers(Buffer buffer, int index, int end) {
        int at = VAR_INT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long count = VAR_INT.decode(buffer, index);
        if (count < 0 || count > end - at) {
            return -1;
        }
        for (int layer = 0; layer < count && at >= 0; layer++) {
            at = skipArray(buffer, at, end, Byte.BYTES, LAYER_BYTES);
        }
        return at;
    }

    private static int skipArray(Buffer buffer, int index, int end, int size, int max) {
        int at = VAR_INT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long count = VAR_INT.decode(buffer, index);
        return count < 0 || count > max || count > (end - at) / size ? -1 : at + (int) count * size;
    }

    @Override
    public LightData decode(Buffer buffer, int index) {
        return new LightData(new ByteSpan(new ByteSpan(buffer, index, skip(buffer, index, buffer.length())).copy()));
    }

    @Override
    public int encode(Buffer buffer, int index, LightData value) {
        return value.bytes().copyTo(buffer, index);
    }
}
