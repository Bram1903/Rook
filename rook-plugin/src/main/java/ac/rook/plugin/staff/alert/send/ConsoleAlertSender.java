/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.send;

import ac.rook.core.RookLogger;
import ac.rook.core.alert.Alert;
import ac.rook.core.alert.AlertConfig;
import ac.rook.core.alert.AlertKind;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.alert.ConnectionAlert;
import ac.rook.core.alert.MitigationAlert;
import ac.rook.core.config.ConfigHolder;
import ac.rook.core.mitigation.limit.LimitAction;
import ac.rook.plugin.staff.alert.shown.ShownMessage;
import ac.rook.plugin.staff.alert.shown.Snapshots;

public final class ConsoleAlertSender implements AlertSender {

    private final ConfigHolder config;
    private final AlertFormat format;

    public ConsoleAlertSender(ConfigHolder config, AlertFormat format) {
        this.config = config;
        this.format = format;
    }

    @Override
    public void send(Alert alert) {
        AlertConfig alerts = config.current().alerts();
        switch (alert) {
            case CheckAlert _ -> info(alerts.console().contains(AlertKind.CHECKS), alert);
            case MitigationAlert _ -> info(alerts.console().contains(AlertKind.MITIGATIONS), alert);
            case ConnectionAlert connection -> {
                if (connection.applied().action() == LimitAction.DISCONNECT) {
                    RookLogger.LOG.warn(format.console(Snapshots.of(alert)));
                } else {
                    info(alerts.console().contains(AlertKind.CONNECTION), alert);
                }
            }
        }
    }

    @Override
    public void sendVerbose(CheckAlert alert) {
        info(config.current().alerts().console().contains(AlertKind.VERBOSE), alert);
    }

    @Override
    public void show(ShownMessage message) {
        if (config.current().alerts().console().contains(message.kind())) {
            RookLogger.LOG.info(message.console().get());
        }
    }

    private void info(boolean prints, Alert alert) {
        if (prints) {
            RookLogger.LOG.info(format.console(Snapshots.of(alert)));
        }
    }
}
