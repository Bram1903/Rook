/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.hit;

import lombok.Getter;

public enum BlockHitReason {
    ROTATED_BY_VEHICLE("the vehicle rotates the player before its rotation is sent"),
    ROTATED_BY_SERVER("the server may have rotated the head a rider looks along"),
    LOADING("the client sends no rotation while it loads"),
    CAMERA("the camera may be on another entity"),
    SPECTATOR("the player is a spectator"),
    PIERCING_WEAPON("the item in hand may be a piercing weapon"),
    BLOCK_NOT_CERTAIN("the block is not certain"),
    PISTON_MAY_PUSH("a moving piston may push the block past its cell"),
    SHAPE_NOT_KNOWN("the block's shape is not certain"),
    INTERACTION_SHAPE("the block's interaction shape may name the face");

    @Getter
    private final String description;

    BlockHitReason(String description) {
        this.description = description;
    }
}
