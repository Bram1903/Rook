/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.stack.patch;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.world.item.component.ResolvedComponent;
import org.jspecify.annotations.Nullable;

public final class EncodedValue implements AddedEntry {
    private static final int LONG = 64;
    private static final int UNKNOWN = 0;
    private static final DifferingValues DIFFERING = new DifferingValues();

    private final ResolvedComponent<?> component;
    private final Buffer bytes;
    private final int start;
    private final int end;
    private @Nullable Object value;
    private long hash;

    public EncodedValue(ResolvedComponent<?> component, Buffer bytes, int start, int end) {
        this.component = component;
        this.bytes = bytes;
        this.start = start;
        this.end = end;
    }

    @Override
    public ResolvedComponent<?> component() {
        return component;
    }

    // values are immutable, so two threads that both decode it get the same
    @Override
    public Object value() {
        Object decoded = value;
        if (decoded == null) {
            decoded = component.codec().decode(bytes, start);
            value = decoded;
        }
        return decoded;
    }

    public int write(Buffer buffer, int index) {
        buffer.putBytes(index, bytes, start, end - start);
        return index + end - start;
    }

    public boolean sameBytes(EncodedValue other) {
        int length = end - start;
        return length == other.end - other.start
                && (length <= LONG || hash() == other.hash())
                && bytes.sameBytes(start, other.bytes, other.start, length);
    }

    public boolean isKnownToDifferFrom(EncodedValue other) {
        return isLong() && other.isLong() && DIFFERING.holds(hash(), other.hash());
    }

    // two long values are compared in full once, and their copies are told apart by their bytes from then on
    public void foundToDifferFrom(EncodedValue other) {
        if (isLong() && other.isLong()) {
            DIFFERING.add(hash(), other.hash());
        }
    }

    public boolean isLong() {
        return end - start > LONG;
    }

    private long hash() {
        long known = hash;
        if (known == UNKNOWN) {
            known = DIFFERING.hash(component.id(), bytes, start, end - start);
            hash = known;
        }
        return known;
    }
}
