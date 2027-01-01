/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.send;

import ac.rook.api.alert.RookAlertSnapshot;
import ac.rook.core.alert.PlayerStats;
import ac.rook.core.config.message.Message;
import ac.rook.core.config.message.alert.AlertText;
import ac.rook.core.config.message.alert.hover.ConnectionHoverText;
import ac.rook.core.config.message.alert.hover.HoverText;
import ac.rook.plugin.staff.alert.shown.Snapshots;

import java.util.ArrayList;
import java.util.List;

record AlertHover(AlertText text) {

    private static final Message BLANK = Message.of("");
    private static final String UNMEASURED = Integer.toString(PlayerStats.UNMEASURED);
    private static final String NO_CLICKS = "0";

    List<Message> lines(RookAlertSnapshot alert) {
        List<Message> lines = new ArrayList<>();
        addPart(lines, alert, cause(alert));
        addPart(lines, alert, player(alert));
        addPart(lines, alert, List.of(text.hover().copy()));
        return lines;
    }

    private static void addPart(List<Message> lines, RookAlertSnapshot alert, List<Message> part) {
        List<Message> shown = part.stream()
                .filter(line -> alert.values().keySet().containsAll(line.used()))
                .toList();
        if (!lines.isEmpty() && !shown.isEmpty()) {
            lines.add(BLANK);
        }
        lines.addAll(shown);
    }

    private List<Message> cause(RookAlertSnapshot alert) {
        return switch (alert.feed()) {
            case CHECKS, VERBOSE -> check(alert);
            case MITIGATIONS -> List.of(text.mitigation().hover().duration());
            case CONNECTION -> connection(alert);
        };
    }

    private List<Message> check(RookAlertSnapshot alert) {
        HoverText hover = text.hover();
        List<Message> lines = new ArrayList<>();
        if (Boolean.parseBoolean(alert.values().get(Snapshots.FAMILY))) {
            lines.add(hover.types());
        } else if (has(alert, "description")) {
            lines.add(hover.description());
        }
        addDetail(lines, alert);
        return lines;
    }

    private List<Message> connection(RookAlertSnapshot alert) {
        ConnectionHoverText hover = text.connection().hover();
        List<Message> lines = new ArrayList<>();
        lines.add(hover.description());
        addDetail(lines, alert);
        lines.add(hover.notViolation());
        return lines;
    }

    private void addDetail(List<Message> lines, RookAlertSnapshot alert) {
        if (has(alert, "details")) {
            lines.add(text.hover().detail());
        }
    }

    private List<Message> player(RookAlertSnapshot alert) {
        List<Message> lines = new ArrayList<>();
        if (has(alert, "client")) {
            lines.add(text.hover().client());
        }
        if (!UNMEASURED.equals(alert.values().get("ping"))) {
            lines.add(text.hover().ping());
        }
        if (clicks(alert, "left") || clicks(alert, "right")) {
            lines.add(text.hover().clicks());
        }
        return lines;
    }

    private static boolean clicks(RookAlertSnapshot alert, String button) {
        return has(alert, button) && !NO_CLICKS.equals(alert.values().get(button));
    }

    private static boolean has(RookAlertSnapshot alert, String name) {
        return !alert.values().getOrDefault(name, "").isEmpty();
    }
}
