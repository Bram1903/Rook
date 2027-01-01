/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.field.values;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.field.UnwritableField;
import ac.rook.protocol.codec.sent.SentItems;
import ac.rook.protocol.packet.codec.PacketLayout;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

abstract class PacketBytes {
    private static final int[] NOT_POINTED = new int[0];
    private static final int NOT_WALKED = -1;
    private static final int WALKED_FIELD_CODEC = 1;
    private static final int WALKED_ITEM = 2;
    private static final int WALKED_START = 3;

    final PacketLayout layout;
    private int[] offsets = NOT_POINTED;
    private @Nullable Buffer buffer;
    private int end;
    private int found;

    PacketBytes(PacketLayout layout) {
        this.layout = layout;
    }

    final void point(Buffer buffer, int start, int end) {
        if (offsets.length == 0) {
            offsets = new int[layout.size() + 1];
        }
        this.buffer = buffer;
        this.end = end;
        offsets[0] = start;
        found = 1;
        if (offsets.length > walked(WALKED_FIELD_CODEC)) {
            offsets[walked(WALKED_FIELD_CODEC)] = NOT_WALKED;
        }
    }

    // the item of a list a reader walked to last sits after the offsets, so a walk in order finds each item once
    final int itemStart(int position, int item, SentItems items) {
        Buffer sent = buffer();
        if (offsets.length <= walked(WALKED_START)) {
            offsets = Arrays.copyOf(offsets, walked(WALKED_START) + 1);
            offsets[walked(WALKED_FIELD_CODEC)] = NOT_WALKED;
        }
        if (offsets[walked(WALKED_FIELD_CODEC)] != position || item < offsets[walked(WALKED_ITEM)]) {
            offsets[walked(WALKED_FIELD_CODEC)] = position;
            offsets[walked(WALKED_ITEM)] = 0;
            offsets[walked(WALKED_START)] = items.firstItem(sent, start(position));
        }
        while (offsets[walked(WALKED_ITEM)] < item) {
            offsets[walked(WALKED_START)] = items.nextItem(sent, offsets[walked(WALKED_START)]);
            offsets[walked(WALKED_ITEM)]++;
        }
        return offsets[walked(WALKED_START)];
    }

    private int walked(int part) {
        return layout.size() + part;
    }

    final boolean present() {
        return buffer != null;
    }

    final Buffer buffer() {
        Buffer stored = buffer;
        if (stored == null) {
            throw new IllegalStateException("No bytes in the packet");
        }
        return stored;
    }

    public final boolean check() {
        Buffer stored = buffer();
        if (layout.fixedOffsets().whole(end - offsets[0])) {
            return true;
        }
        if (found == 1) {
            found = layout.fixedOffsets().fill(offsets, end);
        }
        while (found <= layout.size()) {
            int next = layout.skip(found - 1, stored, offsets[found - 1], end);
            if (next < 0) {
                return false;
            }
            offsets[found++] = next;
        }
        return offsets[layout.size()] == end;
    }

    // the fields as they were sent
    public final byte[] copy() {
        return buffer().copy(offsets[0], end - offsets[0]);
    }

    public final int failedField() {
        return found - 1;
    }

    public final int failedOffset() {
        return offsets[found - 1];
    }

    public final int start() {
        return offsets[0];
    }

    public final int end() {
        return end;
    }

    final int start(int position) {
        int inRun = layout.fixedOffsets().start(position, offsets[0], end);
        return inRun >= 0 ? inRun : walkedStart(position);
    }

    private int walkedStart(int position) {
        walk(position + 1);
        return offsets[position];
    }

    final int end(int position) {
        walk(position + 1);
        return offsets[position + 1];
    }

    final int copy(Buffer out, int index) {
        int start = offsets[0];
        out.putBytes(index, buffer(), start, end - start);
        return index + end - start;
    }

    final int copy(int from, int to, Buffer out, int index) {
        walk(to);
        int start = offsets[from];
        int stop = offsets[to];
        out.putBytes(index, buffer(), start, stop - start);
        return index + stop - start;
    }

    final int encode(Buffer out, int index, long set, FieldValues values) {
        if (present() && set == 0) {
            return copy(out, index);
        }
        int at = index;
        int position = 0;
        while (position < layout.size()) {
            if (written(position, set)) {
                at = encode(position, out, at, values);
                position++;
            } else {
                int untouched = position + 1;
                while (untouched < layout.size() && !written(untouched, set)) {
                    untouched++;
                }
                at = copy(position, untouched, out, at);
                position = untouched;
            }
        }
        return at;
    }

    private int encode(int position, Buffer out, int index, FieldValues values) {
        try {
            return layout.fieldCodec(position).encode(out, index, values);
        } catch (UnwritableField thrown) {
            throw thrown;
        } catch (IllegalArgumentException thrown) {
            throw new UnwritableField(Long.numberOfTrailingZeros(layout.fields(position)), null, thrown);
        }
    }

    final void decodeAll(StoredValues values) {
        if (!present()) {
            return;
        }
        Buffer stored = buffer();
        for (int position = 0; position < layout.size(); position++) {
            layout.fieldCodec(position).decode(stored, start(position), end(position), values);
        }
    }

    private boolean written(int position, long set) {
        return !present() || (set & layout.fields(position)) != 0;
    }

    private void walk(int position) {
        Buffer stored = buffer();
        if (found == 1) {
            found = layout.fixedOffsets().fill(offsets, end);
        }
        while (found <= position) {
            int next = layout.skip(found - 1, stored, offsets[found - 1], end);
            if (next < 0) {
                throw new IllegalStateException("Packet ends inside field codec " + (found - 1));
            }
            offsets[found++] = next;
        }
    }
}
