/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.control;

import ac.rook.protocol.world.item.ItemType;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

public enum Control {
    GUI(0, ItemType.COMPARATOR),
    BACK(3, ItemType.ARROW),
    PAUSE(4, ItemType.CLOCK),
    FORWARD(5, ItemType.SPECTRAL_ARROW),
    LEAVE(8, ItemType.BARRIER);

    @Getter
    private final int slot;

    @Getter
    private final ItemType item;

    Control(int slot, ItemType item) {
        this.slot = slot;
        this.item = item;
    }

    public static Optional<Control> in(int slot) {
        return Arrays.stream(values()).filter(control -> control.slot == slot).findFirst();
    }
}
