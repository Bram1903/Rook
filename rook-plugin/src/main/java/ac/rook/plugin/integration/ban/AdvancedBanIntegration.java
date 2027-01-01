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
import me.leoko.advancedban.bukkit.event.PunishmentEvent;
import me.leoko.advancedban.utils.Punishment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public final class AdvancedBanIntegration implements Integration, Listener {

    private static final String SOURCE = "AdvancedBan";

    private static final String CONSOLE = "CONSOLE";

    private final Plugin rook;
    private final ExternalPunishments punishments;

    public AdvancedBanIntegration(Plugin rook, ExternalPunishments punishments) {
        this.rook = rook;
        this.punishments = punishments;
    }

    @Override
    public void start() {
        rook.getServer().getPluginManager().registerEvents(this, rook);
    }

    @Override
    public void stop() {
        HandlerList.unregisterAll(this);
    }

    @EventHandler
    public void onPunishment(PunishmentEvent event) {
        Punishment punishment = event.getPunishment();
        // by name, since a ban of an address has the address in place of the UUID
        Player player = rook.getServer().getPlayerExact(punishment.getName());
        if (player != null) {
            type(punishment)
                    .ifPresent(type -> punishments.add(player.getUniqueId(), externalPunishment(punishment, type)));
        }
    }

    private static ExternalPunishment externalPunishment(Punishment punishment, RookPunishmentType type) {
        Optional<Duration> duration = punishment.getType().isTemp()
                ? Optional.of(Duration.ofMillis(punishment.getEnd() - punishment.getStart()))
                : Optional.empty();
        return new ExternalPunishment(
                SOURCE,
                type,
                Objects.requireNonNullElse(punishment.getReason(), ""),
                Issuer.of(punishment.getOperator(), !CONSOLE.equalsIgnoreCase(punishment.getOperator())),
                duration);
    }

    private static Optional<RookPunishmentType> type(Punishment punishment) {
        return switch (punishment.getType().getBasic()) {
            case BAN -> Optional.of(RookPunishmentType.BAN);
            case KICK -> Optional.of(RookPunishmentType.KICK);
            case MUTE -> Optional.of(RookPunishmentType.MUTE);
            case WARNING -> Optional.of(RookPunishmentType.WARNING);
            default -> Optional.empty();
        };
    }
}
