/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.ghost;

// what became of a click the client predicted, each one final over those before it
public enum GhostOutcome {
    OPEN,
    DENIED, // the client has it until the ack
    MITIGATED,
    CANCELLED; // a click that changed nothing on the client either

    public boolean denied() {
        return this == DENIED || this == MITIGATED;
    }

    public boolean setsBack() {
        return this == MITIGATED || this == CANCELLED;
    }
}
