/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.tick.position;

import ac.rook.protocol.geometry.vector.Vector3d;
import lombok.Getter;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

@Getter
@Setter
public final class TickTeleports {

    private final AcceptedTeleport accepted = new AcceptedTeleport();

    private boolean teleported;
    private boolean wasTeleported;
    private boolean positionPending;
    private long sent;
    private @Nullable Vector3d landed;
}
