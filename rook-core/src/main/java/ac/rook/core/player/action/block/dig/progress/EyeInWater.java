/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.block.dig.progress;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.BlockRange;
import ac.rook.core.player.action.aim.eye.Eye;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.level.material.Fluid;

final class EyeInWater {

    private final PacketWorld world;
    private final Eye eye;
    private final BlockRange blocks = new BlockRange();
    private boolean everyCell;
    private boolean anyCell;

    EyeInWater(PacketWorld world, Eye eye) {
        this.world = world;
        this.eye = eye;
    }

    TriState at(PossiblePosition feet) {
        if (feet.tooWide()) {
            return TriState.UNKNOWN;
        }
        everyCell = true;
        anyCell = false;
        for (int index = 0; index < eye.possibleCount(); index++) {
            double height = eye.possible(index);
            blocks.set(
                    feet.minX() - SentPosition.THRESHOLD,
                    feet.minY() - SentPosition.THRESHOLD + height,
                    feet.minZ() - SentPosition.THRESHOLD,
                    feet.maxX() + SentPosition.THRESHOLD,
                    feet.maxY() + SentPosition.THRESHOLD + height,
                    feet.maxZ() + SentPosition.THRESHOLD);
            double eyeY = feet.maxY() + SentPosition.THRESHOLD + height;
            while (blocks.next()) {
                TriState water = water(blocks.x(), blocks.y(), blocks.z());
                everyCell &= water.isTrue()
                        && (blocks.y() < blocks.maxY() || surfaceAbove(eyeY, blocks.x(), blocks.y(), blocks.z()));
                anyCell |= water.canBeTrue();
            }
        }
        if (everyCell) {
            return TriState.TRUE;
        }
        return anyCell ? TriState.UNKNOWN : TriState.FALSE;
    }

    // FlowingFluid.getHeight
    private boolean surfaceAbove(double eyeY, int x, int y, int z) {
        return world.block(x, y, z)
                        .matches(state -> eyeY < y + state.fluidState().ownHeight())
                        .isTrue()
                || water(x, y + 1, z).isTrue();
    }

    private TriState water(int x, int y, int z) {
        return world.block(x, y, z).matches(EyeInWater::isWater);
    }

    private static boolean isWater(BlockState state) {
        Fluid fluid = state.fluidState().type();
        return fluid.equals(Fluid.WATER) || fluid.equals(Fluid.FLOWING_WATER);
    }
}
