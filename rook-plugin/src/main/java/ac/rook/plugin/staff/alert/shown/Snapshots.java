/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.shown;

import ac.rook.api.alert.RookAlertFeed;
import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.core.alert.Alert;
import ac.rook.core.alert.AlertKind;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.alert.ConnectionAlert;
import ac.rook.core.alert.MitigationAlert;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Snapshots {

    public static final String FAMILY = "family";
    private static final String MITIGATES = "mitigates";

    private Snapshots() {}

    public static RookAlertSnapshot of(Alert alert) {
        return switch (alert) {
            case CheckAlert check -> of(RookAlertFeed.CHECKS, check);
            case MitigationAlert _ ->
                RookAlertSnapshot.of(RookAlertFeed.MITIGATIONS, alert.uniqueId(), alert.placeholders());
            case ConnectionAlert _ ->
                RookAlertSnapshot.of(RookAlertFeed.CONNECTION, alert.uniqueId(), alert.placeholders());
        };
    }

    public static RookAlertSnapshot ofVerbose(CheckAlert alert) {
        return of(RookAlertFeed.VERBOSE, alert);
    }

    private static RookAlertSnapshot of(RookAlertFeed feed, CheckAlert alert) {
        Map<String, String> values = new LinkedHashMap<>(alert.placeholders());
        if (alert.group().ofFamily()) {
            values.put(FAMILY, "true");
        }
        if (alert.ofCheck()) {
            values.put(MITIGATES, Boolean.toString(alert.mitigates()));
        }
        return RookAlertSnapshot.of(feed, alert.uniqueId(), values);
    }

    public static AlertKind kind(RookAlertFeed feed) {
        return switch (feed) {
            case CHECKS -> AlertKind.CHECKS;
            case VERBOSE -> AlertKind.VERBOSE;
            case MITIGATIONS -> AlertKind.MITIGATIONS;
            case CONNECTION -> AlertKind.CONNECTION;
        };
    }
}
