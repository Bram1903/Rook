/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.playback.alert;

import ac.rook.core.mitigation.recorded.cancel.CancelReason;

public sealed interface Cancellation {

    // one the server never got
    record Packet(String type, CancelReason reason) implements Cancellation {}

    // one the server was at, by the mitigation that ran and the name of the server's event
    record Action(String mitigation, String event) implements Cancellation {}
}
