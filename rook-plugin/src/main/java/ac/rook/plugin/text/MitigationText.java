/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.text;

import ac.rook.api.check.RookCheck;
import ac.rook.api.mitigation.RookMitigation;
import ac.rook.api.mitigation.RookMitigationType;
import ac.rook.core.config.DurationText;
import ac.rook.core.mitigation.MitigationType;
import org.bukkit.plugin.Plugin;

import java.util.Optional;

public final class MitigationText {

    private MitigationText() {}

    public static String name(RookMitigation mitigation) {
        return MitigationType.valueOf(mitigation.type().name()).displayName();
    }

    // a hit on the player is divided by the factor of the defense, everything else is multiplied by its factor
    public static long changePercent(RookMitigation mitigation) {
        double factor = mitigation.factor();
        double change = mitigation.type() == RookMitigationType.DEFENSE ? 1.0 / factor - 1.0 : 1.0 - factor;
        return Math.round(change * 100.0);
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
