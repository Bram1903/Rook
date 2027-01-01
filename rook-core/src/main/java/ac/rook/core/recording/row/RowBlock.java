/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.row;

import ac.rook.core.recording.bytes.ByteWriter;
import ac.rook.core.recording.event.EventCodec;
import ac.rook.core.recording.event.EventType;
import lombok.Getter;

// filled on the player's thread and read on the writer's, never written to a file. A row is the number of its
// description, its time since the row before, the serial of a packet, and its values
public final class RowBlock {

    public static final int DOES_NOT_FIT = -1;

    private static final int MAX_HEAD_BYTES = 4 * 10; // four numbers of up to ten bytes

    private static final BlockPool NO_POOL = new BlockPool();

    private final ByteWriter out;
    private final int capacity;
    private final BlockPool pool;
    private final Descriptions descriptions;

    @Getter
    private long firstNanos;

    private long previousNanos;

    public RowBlock(byte[] block, Descriptions descriptions) {
        this.out = new ByteWriter(block);
        this.capacity = block.length;
        this.pool = NO_POOL;
        this.descriptions = descriptions;
    }

    // starts in a small array and moves to a full one when a row needs it
    public RowBlock(BlockPool pool, Descriptions descriptions) {
        this.out = new ByteWriter(pool.small());
        this.capacity = BlockPool.FULL_BYTES;
        this.pool = pool;
        this.descriptions = descriptions;
    }

    public byte[] bytes() {
        return out.array();
    }

    public boolean isEmpty() {
        return out.length() == 0;
    }

    public int packet(long nanos, int flags, byte[] phase, long serial, byte[] origin, int length) {
        if (!fits(length)) {
            return DOES_NOT_FIT;
        }
        start(descriptions.packet(flags, phase, origin), nanos);
        out.varLong(serial);
        out.varLong(length);
        return out.skip(length);
    }

    public <E> boolean event(long nanos, EventType<E> type, E event) {
        int length = EventCodec.size(type, event, nanos);
        if (!fits(length)) {
            return false;
        }
        start(descriptions.event(type), nanos);
        out.varLong(length);
        EventCodec.write(type, event, nanos, out);
        return true;
    }

    public Rows rows() {
        return new Rows(out.array(), out.length(), descriptions);
    }

    // a row larger than a block gets a block of its own, in an array that grew with it
    private boolean fits(int length) {
        byte[] array = out.array();
        int needed = out.length() + MAX_HEAD_BYTES + length;
        if (!isEmpty() && needed > Math.max(capacity, array.length)) {
            return false;
        }
        if (needed > array.length && array.length < capacity) {
            pool.release(out.moveTo(pool.full()));
        }
        return true;
    }

    private void start(int description, long nanos) {
        if (isEmpty()) {
            firstNanos = nanos;
        }
        out.varLong(description);
        out.signed(nanos - previousNanos);
        previousNanos = nanos;
    }
}
