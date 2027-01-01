/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.integration.ban;

import ac.rook.api.punishment.RookPunishmentType;
import ac.rook.plugin.integration.Integration;
import ac.rook.plugin.punishment.external.ExternalPunishment;
import ac.rook.plugin.punishment.external.ExternalPunishments;
import ac.rook.plugin.punishment.external.issuer.Issuer;
import litebans.api.Entry;
import litebans.api.Events;
import org.jspecify.annotations.Nullable;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class LiteBansIntegration extends Events.Listener implements Integration {

    private static final String SOURCE = "LiteBans";

    private final ExternalPunishments punishments;

    public LiteBansIntegration(ExternalPunishments punishments) {
        this.punishments = punishments;
    }

    @Override
    public void start() {
        Events.get().register(this);
    }

    @Override
    public void stop() {
        Events.get().unregister(this);
    }

    @Override
    public void entryAdded(Entry entry) {
        Optional<UUID> player = uuid(entry.getUuid());
        Optional<RookPunishmentType> type = type(entry);
        if (player.isPresent() && type.isPresent()) {
            punishments.add(player.get(), punishment(entry, type.get()));
        }
    }

    private static ExternalPunishment punishment(Entry entry, RookPunishmentType type) {
        Optional<Duration> duration = entry.isPermanent()
                ? Optional.empty()
                : Optional.of(Duration.ofMillis(entry.getDateEnd() - entry.getDateStart()));
        return new ExternalPunishment(
                SOURCE,
                type,
                Objects.requireNonNullElse(entry.getReason(), ""),
                Issuer.of(entry.getExecutorName(), uuid(entry.getExecutorUUID()).isPresent()),
                duration);
    }

    private static Optional<RookPunishmentType> type(Entry entry) {
        return switch (entry.getType()) {
            case "ban" -> Optional.of(RookPunishmentType.BAN);
            case "kick" -> Optional.of(RookPunishmentType.KICK);
            case "mute" -> Optional.of(RookPunishmentType.MUTE);
            case "warning" -> Optional.of(RookPunishmentType.WARNING);
            case null, default -> Optional.empty();
        };
    }

    // the console and an address without a player have a word in place of a UUID
    private static Optional<UUID> uuid(@Nullable String text) {
        try {
            return text == null ? Optional.empty() : Optional.of(UUID.fromString(text));
        } catch (IllegalArgumentException _) {
            return Optional.empty();
        }
    }
}
