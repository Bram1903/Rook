/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.api.alert.setting;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.core.alert.AlertKind;
import ac.rook.plugin.api.alert.setting.event.PaperAlertFocusEvent;
import ac.rook.plugin.api.alert.setting.event.PaperAlertTestEvent;
import ac.rook.plugin.api.alert.setting.event.PaperAlertToggleEvent;
import ac.rook.plugin.api.event.EventListeners;
import ac.rook.plugin.api.event.PaperRookEvents;
import ac.rook.plugin.staff.alert.viewer.ViewerListener;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

public final class AlertSettingEvents implements ViewerListener {

    private final EventListeners<PaperAlertToggleEvent> toggles;
    private final EventListeners<PaperAlertFocusEvent> focuses;
    private final EventListeners<PaperAlertTestEvent> tests;

    public AlertSettingEvents(PaperRookEvents events) {
        this.toggles = events.listeners(PaperAlertToggleEvent.class);
        this.focuses = events.listeners(PaperAlertFocusEvent.class);
        this.tests = events.listeners(PaperAlertTestEvent.class);
    }

    @Override
    public Optional<String> switching(UUID viewer, AlertKind kind, boolean on, @Nullable Plugin by) {
        return switch (kind) {
            case CHECKS -> toggling(viewer, RookAlertFeed.CHECKS, on, by);
            case VERBOSE -> toggling(viewer, RookAlertFeed.VERBOSE, on, by);
            case MITIGATIONS -> toggling(viewer, RookAlertFeed.MITIGATIONS, on, by);
            case CONNECTION -> toggling(viewer, RookAlertFeed.CONNECTION, on, by);
            case TEST -> tests.empty() ? Optional.empty() : tests.cancelledBy(new PaperAlertTestEvent(viewer, on, by));
        };
    }

    private Optional<String> toggling(UUID viewer, RookAlertFeed feed, boolean on, @Nullable Plugin by) {
        return toggles.empty()
                ? Optional.empty()
                : toggles.cancelledBy(new PaperAlertToggleEvent(viewer, feed, on, by));
    }

    @Override
    public Optional<String> focusing(UUID viewer, @Nullable UUID player, @Nullable Plugin by) {
        return focuses.empty() ? Optional.empty() : focuses.cancelledBy(new PaperAlertFocusEvent(viewer, player, by));
    }
}
