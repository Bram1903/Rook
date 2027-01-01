/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.staff.alert.send;

import ac.rook.core.alert.Alert;
import ac.rook.core.alert.CheckAlert;
import ac.rook.plugin.staff.alert.shown.ShownMessage;

public interface AlertSender {

    void send(Alert alert);

    // to who watches every flag
    default void sendVerbose(CheckAlert alert) {}

    default void show(ShownMessage message) {}

    // to the player the alert is about, who switched on /rook test
    default void sendTest(CheckAlert alert) {}
}
