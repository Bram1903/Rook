/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.running.MitigationProcessor;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.simulation.result.SimulationResult;

// the client goes on with a sprint whose start was cancelled
public final class SprintResync {

    private final RookPlayer player;
    private long tickStart;
    private volatile boolean due; // read by the server's thread

    public SprintResync(RookPlayer player) {
        this.player = player;
    }

    public boolean due() {
        return due;
    }

    void tickEnd(long nanos) {
        MitigationProcessor mitigations = player.mitigations();
        due = sprinted()
                && mitigations.mitigatedSince(MitigationType.SPRINT, tickStart) == null
                && !mitigations.requested(MitigationType.SPRINT, nanos);
        tickStart = mitigations.packetNumber() + 1;
    }

    private boolean sprinted() {
        SimulationResult result = player.simulation().result();
        return player.flags().sprinting().is(true).isTrue()
                && result.checked()
                && !result.hasOffset()
                && !result.everyFit(branch -> !branch.sprinting());
    }
}
