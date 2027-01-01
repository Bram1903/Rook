/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.codec.string;

import ac.rook.protocol.codec.Buffer;
import ac.rook.protocol.codec.Codec;
import ac.rook.protocol.codec.number.NumberCodec;
import ac.rook.protocol.codec.number.variable.VarIntCodec;
import ac.rook.protocol.registry.Identifier;

public final class IdentifierCodec implements Codec<Identifier> {
    private static final NumberCodec LENGTH = new VarIntCodec();

    private final IdentifierCheck check;
    private final int maxLength;
    private final StringCodec string;

    public IdentifierCodec(IdentifierCheck check, int maxLength) {
        this.check = check;
        this.maxLength = maxLength;
        this.string = new StringCodec(maxLength);
    }

    public IdentifierCodec(IdentifierCheck check) {
        this(check, StringCodec.MAX_CHARACTERS);
    }

    @Override
    public int skip(Buffer buffer, int index, int end) {
        int start = LENGTH.skip(buffer, index, end);
        if (start < 0) {
            return -1;
        }
        long length = LENGTH.decode(buffer, index);
        if (length < 0 || length > maxLength || length > end - start) {
            return -1;
        }
        int stop = start + (int) length;
        int separator = separator(buffer, start, stop);
        if (separator > start && !namespace(buffer, start, separator)) {
            return -1;
        }
        for (int at = separator < 0 ? start : separator + 1; at < stop; at++) {
            if (IdentifierCheck.outsidePath(buffer.byteAt(at))) {
                return -1;
            }
        }
        return stop;
    }

    @Override
    public Identifier decode(Buffer buffer, int index) {
        return Identifier.parse(string.decode(buffer, index));
    }

    @Override
    public int encode(Buffer buffer, int index, Identifier value) {
        if (!check.allows(value)) {
            throw new IllegalArgumentException("Invalid character in identifier " + value);
        }
        return string.encode(buffer, index, value.toString());
    }

    private boolean namespace(Buffer buffer, int start, int stop) {
        boolean allDots = true;
        for (int at = start; at < stop; at++) {
            byte next = buffer.byteAt(at);
            if (!IdentifierCheck.namespaceCharacter(next)) {
                return false;
            }
            allDots &= next == '.';
        }
        return !check.rejectsDotDot(stop - start, allDots);
    }

    private static int separator(Buffer buffer, int start, int stop) {
        for (int at = start; at < stop; at++) {
            if (buffer.byteAt(at) == ':') {
                return at;
            }
        }
        return -1;
    }
}
