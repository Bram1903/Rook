/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.tool;

public final class Unbreakable {
    public static final Unbreakable SHOWN = new Unbreakable(true);
    public static final Unbreakable HIDDEN = new Unbreakable(false);

    private final boolean showInTooltip;

    private Unbreakable(boolean showInTooltip) {
        this.showInTooltip = showInTooltip;
    }

    @Override
    public String toString() {
        return showInTooltip ? "shown" : "hidden";
    }
}
