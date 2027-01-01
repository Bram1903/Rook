/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lookup;

// a client that shows all its text in small capitals sends the names back in them too
final class SmallCapitals {

    private static final String LETTERS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";

    private SmallCapitals() {}

    static String toLetters(String text) {
        StringBuilder letters = new StringBuilder(text.length());
        for (int index = 0; index < text.length(); index++) {
            int letter = LETTERS.indexOf(text.charAt(index));
            letters.append(letter < 0 ? text.charAt(index) : (char) ('a' + letter));
        }
        return letters.toString();
    }
}
