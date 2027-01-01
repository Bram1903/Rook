/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.movement.position;

import ac.rook.core.state.TriState;
import lombok.Getter;

// LocalPlayer.lastOnGround and lastHorizontalCollision, which only LocalPlayer.sendPosition writes
public final class LastStatus {

    @Getter
    private boolean known;

    @Getter
    private boolean onGround;

    private boolean horizontalCollision;
    private int newPlayers;

    @Getter
    private boolean repeated;

    public TriState horizontalCollision() {
        return known ? TriState.of(horizontalCollision) : TriState.UNKNOWN;
    }

    public void moved(boolean onGround, boolean horizontalCollision) {
        this.known = newPlayers == 0;
        this.onGround = onGround;
        this.horizontalCollision = horizontalCollision;
        this.repeated = false;
    }

    public void mayHaveMoved(boolean onGround, boolean horizontalCollision) {
        known &= same(onGround, horizontalCollision);
        repeated = false;
    }

    public void statusOnly(boolean onGround, boolean horizontalCollision) {
        boolean wasSame = known && same(onGround, horizontalCollision);
        moved(onGround, horizontalCollision);
        repeated = wasSame;
    }

    void applyTo(MutablePosition position) {
        position.flags(onGround, horizontalCollision);
    }

    public void newPlayerSent() {
        known = false;
        newPlayers++;
    }

    public void newPlayerReceived() {
        known = false;
        newPlayers--;
    }

    private boolean same(boolean onGround, boolean horizontalCollision) {
        return this.onGround == onGround && this.horizontalCollision == horizontalCollision;
    }
}
