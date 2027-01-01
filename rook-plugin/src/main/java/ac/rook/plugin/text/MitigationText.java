/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import ac.rook.api.check.RookCheck;
import ac.rook.api.mitigation.RookMitigation;
import ac.rook.core.config.DurationText;
import org.bukkit.plugin.Plugin;

import java.util.Optional;

public final class MitigationText {

    private MitigationText() {}

    public static String name(RookMitigation mitigation) {
        String words = PlainText.words(mitigation.type().name());
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    public static String source(RookMitigation mitigation) {
        return mitigation
                .check()
                .map(RookCheck::name)
                .or(() -> mitigation.plugin().map(Plugin::getName))
                .orElse("");
    }

    public static Optional<String> left(RookMitigation mitigation) {
        return mitigation.remaining().map(DurationText::roundedUp);
    }
}
