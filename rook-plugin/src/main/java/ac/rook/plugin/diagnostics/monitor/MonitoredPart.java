/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.plugin.diagnostics.monitor;

import lombok.Getter;

import java.util.List;
import java.util.Optional;

public enum MonitoredPart {
    PACKETS("Packets and tracking"),
    SIMULATION("Simulation", "ac.rook.core.simulation."),
    CHECKS("Checks", "ac.rook.core.check."),
    RECORDING("Recording", "ac.rook.core.recording.", "ac.rook.plugin.recording."),
    REST("Alerts, commands and the rest");

    private static final String ROOK = "ac.rook.";
    private static final String CORE = "ac.rook.core.";

    @Getter
    private final String displayName;

    private final List<String> packages;

    MonitoredPart(String displayName, String... packages) {
        this.displayName = displayName;
        this.packages = List.of(packages);
    }

    // the outermost part, so the simulation a check calls counts for the check. Empty where Rook does not run
    static Optional<MonitoredPart> of(StackTraceElement[] stack) {
        MonitoredPart outermost = null;
        for (int at = stack.length - 1; at >= 0; at--) {
            String type = stack[at].getClassName();
            if (!type.startsWith(ROOK)) {
                continue;
            }
            for (MonitoredPart part : values()) {
                if (part.packages.stream().anyMatch(type::startsWith)) {
                    return Optional.of(part);
                }
            }
            if (outermost == null) {
                outermost = type.startsWith(CORE) ? PACKETS : REST;
            }
        }
        return Optional.ofNullable(outermost);
    }
}
