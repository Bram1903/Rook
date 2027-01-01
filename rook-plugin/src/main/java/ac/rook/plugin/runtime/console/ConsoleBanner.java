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
import net.kyori.adventure.text.format.TextDecoration;

import java.util.ArrayList;
import java.util.List;

public final class ConsoleBanner {

    private static final String SITE = "https://rook.ac";
    private static final String MARGIN = "  ";
    private static final String GAP = "    ";
    private static final String LABEL = "%-8s";

    private final RookDrawing drawing = new RookDrawing();
    private final List<Component> lines = new ArrayList<>();

    public ConsoleBanner(String version) {
        lines.add(Component.text("Rook " + version, Palette.MARK.colour(), TextDecoration.BOLD));
    }

    public ConsoleBanner line(String label, String value) {
        lines.add(Component.text(LABEL.formatted(label + ":"), Palette.BODY.colour())
                .append(Component.text(value, Palette.NAME.colour())));
        return this;
    }

    public Component text() {
        List<Component> beside = new ArrayList<>(lines);
        beside.add(Component.text(SITE, Palette.MARK.colour()));
        int above = (drawing.height() - beside.size()) / 2;

        TextComponent.Builder text = Component.text();
        for (int row = 0; row < drawing.height(); row++) {
            text.append(Component.newline(), Component.text(MARGIN), drawing.row(row));
            int line = row - above;
            if (line >= 0 && line < beside.size()) {
                text.append(Component.text(GAP), beside.get(line));
            }
        }
        return text.build();
    }
}
