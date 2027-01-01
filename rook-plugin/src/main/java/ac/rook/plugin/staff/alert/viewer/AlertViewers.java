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
import ac.rook.core.config.ConfigHolder;
import lombok.Getter;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class AlertViewers {

    private final Map<AlertKind, AlertSwitch> switches = new EnumMap<>(AlertKind.class);
    private final Map<UUID, UUID> focused = new ConcurrentHashMap<>();

    @Getter
    private final AlertSwitch replayMitigations = new AlertSwitch(() -> false, (_, _, _) -> Optional.empty());

    @Getter
    private final AlertSwitch replayChat = new AlertSwitch(() -> true, (_, _, _) -> Optional.empty());

    private final ViewerListener listener;

    public AlertViewers(ConfigHolder config, ViewerListener listener) {
        this.listener = listener;
        for (AlertKind kind : AlertKind.values()) {
            switches.put(
                    kind,
                    new AlertSwitch(
                            () -> kind != AlertKind.TEST
                                    && config.current().alerts().onJoin().contains(kind),
                            (viewer, on, by) -> listener.switching(viewer, kind, on, by)));
        }
    }

    public AlertSwitch of(AlertKind kind) {
        return switches.get(kind);
    }

    public AlertSwitch checks() {
        return of(AlertKind.CHECKS);
    }

    public AlertSwitch verbose() {
        return of(AlertKind.VERBOSE);
    }

    public AlertSwitch mitigations() {
        return of(AlertKind.MITIGATIONS);
    }

    public AlertSwitch connections() {
        return of(AlertKind.CONNECTION);
    }

    // of the player's own flags
    public AlertSwitch tests() {
        return of(AlertKind.TEST);
    }

    // for every player from then on
    public Optional<String> toggleChecks(UUID viewer) {
        Optional<String> cancelledBy = checks().toggle(viewer);
        return cancelledBy.isPresent() ? cancelledBy : unfocus(viewer, null);
    }

    public Optional<UUID> focus(UUID viewer) {
        return Optional.ofNullable(focused.get(viewer));
    }

    public Optional<String> focus(UUID viewer, UUID player) {
        return focus(viewer, player, null);
    }

    public Optional<String> focus(UUID viewer, UUID player, @Nullable Plugin by) {
        if (player.equals(focused.get(viewer))) {
            return Optional.empty();
        }
        Optional<String> cancelledBy = listener.focusing(viewer, player, by);
        if (cancelledBy.isEmpty()) {
            focused.put(viewer, player);
        }
        return cancelledBy;
    }

    public Optional<String> unfocus(UUID viewer, @Nullable Plugin by) {
        if (!focused.containsKey(viewer)) {
            return Optional.empty();
        }
        Optional<String> cancelledBy = listener.focusing(viewer, null, by);
        if (cancelledBy.isEmpty()) {
            focused.remove(viewer);
        }
        return cancelledBy;
    }

    public void left(UUID viewer) {
        focused.remove(viewer);
    }

    public boolean sees(UUID viewer, Alert alert) {
        return switch (alert) {
            case CheckAlert check -> checks().on(viewer) && showsFlagsOf(viewer, check.uniqueId());
            case MitigationAlert _ -> mitigations().on(viewer);
            case ConnectionAlert _ -> connections().on(viewer);
        };
    }

    public boolean sees(UUID viewer, AlertKind kind, UUID player) {
        boolean ofFlags = kind == AlertKind.CHECKS || kind == AlertKind.VERBOSE;
        return of(kind).on(viewer) && (!ofFlags || showsFlagsOf(viewer, player));
    }

    public boolean seesVerboseOf(UUID viewer, UUID player) {
        return verbose().on(viewer) && showsFlagsOf(viewer, player);
    }

    private boolean showsFlagsOf(UUID viewer, UUID player) {
        boolean inTest = viewer.equals(player) && tests().on(viewer);
        UUID only = focused.get(viewer);
        return !inTest && (only == null || only.equals(player));
    }
}
