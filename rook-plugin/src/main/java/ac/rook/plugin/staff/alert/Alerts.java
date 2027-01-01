/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert;

import ac.rook.plugin.runtime.Services;
import ac.rook.plugin.staff.alert.viewer.AlertJoinListener;
import ac.rook.plugin.staff.alert.viewer.AlertViewers;
import ac.rook.plugin.staff.alert.viewer.OnlineViewers;

public record Alerts(AlertViewers viewers, OnlineViewers online, AlertProcessor processor) {

    public static Alerts start(Services rook) {
        AlertViewers viewers = rook.alertViewers();
        OnlineViewers online = OnlineViewers.onPaper(viewers);
        rook.lifecycle().listen(new AlertJoinListener(rook.config(), viewers));
        AlertProcessor processor = AlertProcessor.toChatAndConsole(
                rook.plugin(), rook.config(), rook.serverName(), rook.events(), rook.checks(), online);
        rook.lifecycle().started(processor, AlertProcessor::flush);
        return new Alerts(viewers, online, rook.lifecycle().listen(processor));
    }
}
