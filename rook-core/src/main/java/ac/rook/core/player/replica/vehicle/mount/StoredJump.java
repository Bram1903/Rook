/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.vehicle.mount;

import ac.rook.core.state.TriState;
import lombok.Getter;
import lombok.Setter;

// AbstractHorse.playerJumpPendingScale, which it takes once it is ridden on the ground, so a jump stays after a
// dismount
@Getter
@Setter
public final class StoredJump {

    private static final long NEVER = Long.MIN_VALUE / 2;

    private TriState pending = TriState.FALSE;
    private float scale;
    private boolean offered;
    private long mayHaveJumpedAt = NEVER;
    private long jumpedAt = NEVER;
    private long dashedAt = NEVER;
    private long dashSentAt = NEVER;
    private boolean dashing; // maybe, until it ends a ridden tick on the ground
}
