/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.server;

import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;

// RespawnAnchorBlock.CHARGE, as the client may have it
public record AnchorCharges(int min, int max) {

    public static final AnchorCharges EMPTY = new AnchorCharges(0, 0);
    public static final AnchorCharges UNKNOWN = new AnchorCharges(0, 4);

    public static AnchorCharges of(PossibleBlock block) {
        return switch (block) {
            case PossibleBlock.Certain(BlockState state) -> of(state);
            case PossibleBlock.Either(BlockState first, BlockState second)
            when isAnchor(first) && isAnchor(second) -> of(first).or(of(second));
            case PossibleBlock.Either(BlockState first, BlockState second) -> of(isAnchor(first) ? first : second);
            case PossibleBlock.Unknown _ -> UNKNOWN;
        };
    }

    private static AnchorCharges of(BlockState state) {
        Integer charges = isAnchor(state) ? state.get(BlockProperty.CHARGES) : null;
        return charges == null ? UNKNOWN : new AnchorCharges(charges, charges);
    }

    private static boolean isAnchor(BlockState state) {
        return BlockType.RESPAWN_ANCHOR.equals(state.type());
    }

    public boolean mayBeFull() {
        return max == UNKNOWN.max;
    }

    public boolean full() {
        return min == UNKNOWN.max;
    }

    public AnchorCharges or(AnchorCharges other) {
        return new AnchorCharges(Math.min(min, other.min), Math.max(max, other.max));
    }

    // RespawnAnchorBlock.charge
    public AnchorCharges charge() {
        return new AnchorCharges(Math.min(min + 1, UNKNOWN.max), Math.min(max + 1, UNKNOWN.max));
    }
}
