/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.protocol.world.item.component.value.sign;

import ac.rook.protocol.chat.Text;
import ac.rook.protocol.world.item.DyeColor;

import java.util.List;

public record SignText(List<Text> messages, List<Text> filteredMessages, DyeColor color, boolean hasGlowingText) {
    public SignText {
        messages = List.copyOf(messages);
        filteredMessages = List.copyOf(filteredMessages);
    }

    public SignText withColor(DyeColor color) {
        return new SignText(messages, filteredMessages, color, hasGlowingText);
    }
}
