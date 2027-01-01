/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.log;

import java.util.HexFormat;

final class ControlCharacters {
    private final HexFormat hex = HexFormat.of();

    boolean clean(String text) {
        for (int index = 0; index < text.length(); index++) {
            if (control(text.charAt(index))) {
                return false;
            }
        }
        return true;
    }

    String escape(String text) {
        if (clean(text)) {
            return text;
        }
        StringBuilder escaped = new StringBuilder(text.length() + 16);
        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            if (control(character)) {
                escaped.append("\\u").append(hex.toHexDigits(character));
            } else {
                escaped.append(character);
            }
        }
        return escaped.toString();
    }

    // a line or paragraph separator breaks a line in some viewers of a log, as a line feed does
    private static boolean control(char character) {
        return Character.isISOControl(character) || character == '\u2028' || character == '\u2029';
    }
}
