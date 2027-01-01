/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.config;

import ac.rook.core.config.section.ConfigSection;

public record SimulationConfig(
        SimulationPreset preset,
        boolean simulateFlying,
        boolean preventNoSlow,
        boolean preventGhostClimbing,
        boolean preventNoPush) {

    public static final SimulationConfig DEFAULT =
            new SimulationConfig(SimulationPreset.STRICT, true, true, true, false);

    public static SimulationConfig read(ConfigSection movement, SimulationConfig defaults) {
        String key = movement.text("simulation", defaults.preset().key());
        SimulationPreset preset = SimulationPreset.named(key);
        if (preset == null) {
            movement.report("simulation", "expected strict, balanced or lenient");
            preset = defaults.preset();
        }
        return new SimulationConfig(
                preset,
                movement.bool("simulate-flying", defaults.simulateFlying()),
                movement.bool("prevent-no-slow", defaults.preventNoSlow()),
                movement.bool("prevent-ghost-climbing", defaults.preventGhostClimbing()),
                movement.bool("prevent-no-push", defaults.preventNoPush()));
    }
}
