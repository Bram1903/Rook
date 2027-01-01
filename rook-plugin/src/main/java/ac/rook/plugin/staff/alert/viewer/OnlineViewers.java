/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.viewer;

import ac.rook.core.alert.Alert;
import ac.rook.core.alert.AlertKind;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.alert.ConnectionAlert;
import ac.rook.core.alert.MitigationAlert;
import ac.rook.plugin.staff.command.alerts.ConnectionCommand;
import ac.rook.plugin.staff.command.alerts.MitigationsCommand;
import ac.rook.plugin.staff.command.alerts.TestCommand;
import ac.rook.plugin.staff.command.alerts.VerboseCommand;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class OnlineViewers {

    private static final String ALERTS = "rook.alerts";

    @Getter
    private final AlertViewers viewers;

    private final Supplier<Collection<? extends Player>> online;

    public OnlineViewers(AlertViewers viewers, Supplier<Collection<? extends Player>> online) {
        this.viewers = viewers;
        this.online = online;
    }

    public static OnlineViewers onPaper(AlertViewers viewers) {
        return new OnlineViewers(viewers, Bukkit::getOnlinePlayers);
    }

    // who watches every flag has seen those of the alert
    public List<Player> of(Alert alert) {
        boolean ofCheck = alert instanceof CheckAlert check && check.ofCheck();
        return allowed(kind(alert), viewer -> viewers.sees(viewer, alert))
                .filter(player -> !ofCheck || !seesVerbose(player, alert.uniqueId()))
                .toList();
    }

    public List<Player> ofVerbose(CheckAlert alert) {
        return allowed(AlertKind.VERBOSE, viewer -> viewers.seesVerboseOf(viewer, alert.uniqueId()))
                .toList();
    }

    public List<Player> of(AlertKind kind, UUID player) {
        return allowed(kind, viewer -> viewers.sees(viewer, kind, player)).toList();
    }

    private boolean seesVerbose(Player viewer, UUID player) {
        return viewer.hasPermission(permission(AlertKind.VERBOSE))
                && viewers.seesVerboseOf(viewer.getUniqueId(), player);
    }

    public Set<UUID> watching(AlertKind kind, UUID player) {
        return of(kind, player).stream().map(Player::getUniqueId).collect(Collectors.toUnmodifiableSet());
    }

    public Set<UUID> watching(AlertKind kind) {
        return allowed(kind, viewers.of(kind)::on).map(Player::getUniqueId).collect(Collectors.toUnmodifiableSet());
    }

    public static String permission(AlertKind kind) {
        return switch (kind) {
            case CHECKS -> ALERTS;
            case VERBOSE -> VerboseCommand.INFO.permission();
            case MITIGATIONS -> MitigationsCommand.INFO.permission();
            case CONNECTION -> ConnectionCommand.INFO.permission();
            case TEST -> TestCommand.INFO.permission();
        };
    }

    private static AlertKind kind(Alert alert) {
        return switch (alert) {
            case CheckAlert _ -> AlertKind.CHECKS;
            case MitigationAlert _ -> AlertKind.MITIGATIONS;
            case ConnectionAlert _ -> AlertKind.CONNECTION;
        };
    }

    // off the main thread, where a stream over the server's own list fails as someone leaves
    private Stream<Player> allowed(AlertKind kind, Predicate<UUID> sees) {
        String permission = permission(kind);
        return List.copyOf(online.get()).stream()
                .filter(player -> player.hasPermission(permission) && sees.test(player.getUniqueId()))
                .map(Player.class::cast);
    }
}
