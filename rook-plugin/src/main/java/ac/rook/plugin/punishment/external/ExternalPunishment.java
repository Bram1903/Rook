/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.punishment.external;

import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.core.config.DurationText;
import ac.rook.plugin.punishment.external.issuer.Issuer;

import java.time.Duration;
import java.util.Optional;

// source is the name of a plugin, or SERVER. by is empty where the plugin does not say
public record ExternalPunishment(
        String source, RookPunishmentType type, String reason, Optional<Issuer> by, Optional<Duration> duration) {

    public static final String SERVER = "Server";

    public ExternalPunishment {
        duration = duration.filter(Duration::isPositive);
    }

    boolean byPlayer() {
        return by.filter(Issuer::player).isPresent();
    }

    public boolean removesPlayer() {
        return type == RookPunishmentType.KICK || type == RookPunishmentType.BAN;
    }

    // as it is in a recording, such as "LiteBans by Alex for 7d: Unfair advantage"
    String words() {
        return source
                + by.map(issuer -> " by " + issuer.name()).orElse("")
                + duration.map(time -> " for " + DurationText.text(time)).orElse("")
                + (reason.isBlank() ? "" : ": " + reason);
    }
}
