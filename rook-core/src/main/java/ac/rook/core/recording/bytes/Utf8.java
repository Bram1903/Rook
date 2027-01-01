/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.recording.bytes;

// String.getBytes allocates an array, this writes into one. A lone surrogate becomes a question mark, as in the JDK
final class Utf8 {

    private static final int TWO_BYTES_FROM = 0x80;
    private static final int THREE_BYTES_FROM = 0x800;
    private static final int CONTINUATION = 0x80;
    private static final int CONTINUATION_BITS = 0x3F;

    private Utf8() {}

    static int size(String text) {
        int size = 0;
        for (int index = 0; index < text.length(); index++) {
            char unit = text.charAt(index);
            if (unit < TWO_BYTES_FROM) {
                size++;
            } else if (unit < THREE_BYTES_FROM) {
                size += 2;
            } else if (!Character.isSurrogate(unit)) {
                size += 3;
            } else if (isPair(text, index)) {
                size += 4;
                index++;
            } else {
                size++;
            }
        }
        return size;
    }

    static int write(String text, byte[] into, int from) {
        int at = from;
        for (int index = 0; index < text.length(); index++) {
            char unit = text.charAt(index);
            if (unit < TWO_BYTES_FROM) {
                into[at++] = (byte) unit;
            } else if (unit < THREE_BYTES_FROM) {
                into[at++] = (byte) (0xC0 | unit >> 6);
                into[at++] = continuation(unit);
            } else if (!Character.isSurrogate(unit)) {
                into[at++] = (byte) (0xE0 | unit >> 12);
                into[at++] = continuation(unit >> 6);
                into[at++] = continuation(unit);
            } else if (isPair(text, index)) {
                int point = Character.toCodePoint(unit, text.charAt(++index));
                into[at++] = (byte) (0xF0 | point >> 18);
                into[at++] = continuation(point >> 12);
                into[at++] = continuation(point >> 6);
                into[at++] = continuation(point);
            } else {
                into[at++] = '?';
            }
        }
        return at;
    }

    private static boolean isPair(String text, int index) {
        return Character.isHighSurrogate(text.charAt(index))
                && index + 1 < text.length()
                && Character.isLowSurrogate(text.charAt(index + 1));
    }

    private static byte continuation(int bits) {
        return (byte) (CONTINUATION | bits & CONTINUATION_BITS);
    }
}
