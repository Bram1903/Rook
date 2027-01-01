/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.attack.hit;

import lombok.Getter;

public enum HitReason {
    TARGET_MAY_BE_ABSENT("the target may not be there"),
    TARGET_NOT_EXACT("the position of the target's type is not known exactly"),
    TARGET_DRIVEN("the player may drive the target"),
    TARGET_ON_PLAYER("the target may ride the player"),
    ROTATED_BY_VEHICLE("the vehicle rotates the player before its rotation is sent"),
    ROTATED_BY_SERVER("the server may have rotated the head a rider looks along"),
    LOADING("the client sends no rotation while it loads"),
    CAMERA("the camera may be on another entity"),
    SPECTATOR("the player is a spectator"),
    MOTION_UNKNOWN("the player's speed is not known, which lengthens an attack range");

    @Getter
    private final String description;

    HitReason(String description) {
        this.description = description;
    }
}
