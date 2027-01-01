/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.block.codec;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.codec.number.variable.VarLongCodec;
import ac.rook.protocol.codec.sent.SentItems;
import ac.rook.protocol.geometry.position.SectionPosition;
import ac.rook.protocol.world.block.BlockStates;

public final class SectionChangesCodec implements Codec<BlockChanges>, SentItems {
    private static final NumberCodec COUNT = new VarIntCodec();
    private static final NumberCodec CHANGE = new VarLongCodec();
    private static final int POSITION_BITS = 12;
    private static final int FOUR_BITS = 15;

    private final BlockStates states;

    public SectionChangesCodec(BlockStates states) {
        this.states = states;
    }

    public BlockStates states() {
        return states;
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int at = COUNT.skip(buffer, index, end);
        if (at < 0) {
            return -1;
        }
        long count = COUNT.decode(buffer, index);
        if (count < 0) {
            return -1;
        }
        for (long read = 0; read < count; read++) {
            int next = CHANGE.skip(buffer, at, end);
            if (next < 0 || states.byId(stateId(CHANGE.decode(buffer, at))) == null) {
                return -1;
            }
            at = next;
        }
        return at;
    }

    @Override
    public BlockChanges decode(Buffer buffer, int index) {
        int count = (int) COUNT.decode(buffer, index);
        int at = COUNT.skip(buffer, index, buffer.length());
        int[] positions = new int[count];
        int[] stateIds = new int[count];
        for (int change = 0; change < count; change++) {
            long packed = CHANGE.decode(buffer, at);
            int position = (int) packed;
            positions[change] = BlockChanges.position(x(position), y(position), z(position));
            stateIds[change] = stateId(packed);
            at = CHANGE.skip(buffer, at, buffer.length());
        }
        return new BlockChanges(states, positions, stateIds);
    }

    public void walk(Buffer buffer, int index, SectionPosition section, BlockChangeSink sink) {
        int minX = section.minBlockX();
        int minY = section.minBlockY();
        int minZ = section.minBlockZ();
        int at = firstItem(buffer, index);
        for (int left = count(buffer, index); left > 0; left--) {
            long packed = CHANGE.decode(buffer, at);
            int position = (int) packed;
            sink.change(minX + x(position), minY + y(position), minZ + z(position), stateId(packed));
            at = nextItem(buffer, at);
        }
    }

    @Override
    public int encode(Buffer buffer, int index, BlockChanges value) {
        int at = COUNT.encode(buffer, index, value.size());
        for (int change = 0; change < value.size(); change++) {
            int position = value.x(change) << 8 | value.z(change) << 4 | (value.y(change) & FOUR_BITS);
            at = CHANGE.encode(buffer, at, (long) value.stateId(states, change) << POSITION_BITS | position);
        }
        return at;
    }

    @Override
    public int count(Buffer buffer, int index) {
        return (int) COUNT.decode(buffer, index);
    }

    @Override
    public int firstItem(Buffer buffer, int index) {
        return COUNT.skip(buffer, index, buffer.length());
    }

    @Override
    public int nextItem(Buffer buffer, int at) {
        return CHANGE.skip(buffer, at, buffer.length());
    }

    public int x(Buffer buffer, int at) {
        return x((int) CHANGE.decode(buffer, at));
    }

    public int y(Buffer buffer, int at) {
        return y((int) CHANGE.decode(buffer, at));
    }

    public int z(Buffer buffer, int at) {
        return z((int) CHANGE.decode(buffer, at));
    }

    public int stateId(Buffer buffer, int at) {
        return stateId(CHANGE.decode(buffer, at));
    }

    private static int x(int position) {
        return position >> 8 & FOUR_BITS;
    }

    private static int y(int position) {
        return position & FOUR_BITS;
    }

    private static int z(int position) {
        return position >> 4 & FOUR_BITS;
    }

    private static int stateId(long packed) {
        long id = packed >>> POSITION_BITS;
        return id > Integer.MAX_VALUE ? -1 : (int) id;
    }
}
