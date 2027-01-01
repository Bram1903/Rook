/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.runtime.console;

import ac.rook.plugin.text.Palette;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextColor;

import java.util.List;

final class RookDrawing {

    private static final List<String> ROWS = List.of(
            "  ████  ████  ████  ",
            "  ████████████████  ",
            "   ▀▀██████████▀▀   ",
            "     ██████████     ",
            "     ██████████     ",
            "     ██████████     ",
            "    ▄██████████▄    ",
            "   ██████████████   ",
            "  ████████████████  ",
            " ██████████████████ ");
    private static final float LIGHT_AT_LEFT_EDGE = 0.2F;
    private static final float SHADOW_AT_RIGHT_EDGE = 0.35F;

    int height() {
        return ROWS.size();
    }

    Component row(int row) {
        String cells = ROWS.get(row);
        TextColor middle = middleColour(row);
        TextComponent.Builder drawn = Component.text();
        for (int column = 0; column < cells.length(); column++) {
            drawn.append(Component.text(cells.charAt(column), shade(middle, fromMiddle(column, cells.length()))));
        }
        return drawn.build();
    }

    private static TextColor middleColour(int row) {
        float down = (float) row / (ROWS.size() - 1);
        return TextColor.lerp(down, Palette.NAME.colour(), Palette.MARK.colour());
    }

    private static float fromMiddle(int column, int width) {
        return (2 * column + 1 - width) / (float) width;
    }

    private static TextColor shade(TextColor middle, float fromMiddle) {
        if (fromMiddle < 0.0F) {
            return TextColor.lerp(-fromMiddle * LIGHT_AT_LEFT_EDGE, middle, Palette.NAME.colour());
        }
        return TextColor.lerp(fromMiddle * SHADOW_AT_RIGHT_EDGE, middle, Palette.SHADOW.colour());
    }
}
