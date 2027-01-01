/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.config.message.alert;

import ac.rook.core.alert.AlertPlaceholder;
import ac.rook.core.alert.CheckAlert;
import ac.rook.core.alert.ConnectionAlert;
import ac.rook.core.alert.MitigationAlert;
import ac.rook.core.config.message.Message;

import java.util.ArrayList;
import java.util.List;

public enum AlertLine {
    CHECK(AlertPlaceholder.names(CheckAlert.PLACEHOLDERS)),
    CONNECTION(AlertPlaceholder.names(ConnectionAlert.PLACEHOLDERS)),
    MITIGATION(AlertPlaceholder.names(MitigationAlert.PLACEHOLDERS)),
    BOTH(CHECK.placeholders.stream()
            .filter(CONNECTION.placeholders::contains)
            .filter(MITIGATION.placeholders::contains)
            .toList());

    private final List<String> placeholders;

    AlertLine(List<String> placeholders) {
        this.placeholders = placeholders;
    }

    public Message of(String text) {
        return Message.of(text, placeholders);
    }

    public Message of(String text, String more) {
        List<String> names = new ArrayList<>(placeholders);
        names.add(more);
        return Message.of(text, names);
    }

    public Message hover(String label, String value) {
        return of("<label>" + label + ": <name>" + value);
    }
}
