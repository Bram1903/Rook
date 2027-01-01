/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class PlainText {

    // characters another plugin could read as a colour, a tag or a placeholder
    private static final Pattern FORMATTING = Pattern.compile("[\\p{Cntrl}§&<>%]");
    private static final int MAX_LENGTH = 64;
    private static final int MAX_BRAND_LENGTH = 40;

    private PlainText() {}

    // a constant or an id, such as BLOCK_BREAK, as a person reads it
    public static String words(String name) {
        return name.toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    public static String of(String text) {
        String plain = FORMATTING.matcher(text).replaceAll("");
        return plain.substring(0, Math.min(plain.length(), MAX_LENGTH));
    }

    // a client can send any brand, and one that shows it reads a section sign as a colour
    public static String brand(String brand) {
        return brand(brand, MAX_BRAND_LENGTH);
    }

    public static String brand(String brand, int maxLength) {
        return brand.codePoints()
                .filter(character -> !Character.isISOControl(character) && character != '§')
                .limit(maxLength)
                .mapToObj(Character::toString)
                .collect(Collectors.joining());
    }
}
