/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.vehicle;

import ac.rook.core.state.TriState;
import ac.rook.core.world.collision.fluid.Fluids;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public final class UncontrolledMount {

    private final Fluids fluids = new Fluids();
    private boolean pushedByFluids; // Entity.isPushedByFluid
    private boolean mayEnterWater; // with its last steered move
    private TriState undragged = TriState.UNKNOWN; // to where the server has it
    private boolean mayBeStopped; // LivingEntity.travelRidden, of one that another player drives
    private TriState floats = TriState.FALSE; // Strider.floatStrider

    public void clear() {
        fluids.clear();
        pushedByFluids = false;
        mayEnterWater = false;
        undragged = TriState.UNKNOWN;
        mayBeStopped = false;
        floats = TriState.FALSE;
    }
}
