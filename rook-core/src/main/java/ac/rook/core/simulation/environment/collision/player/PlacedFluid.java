/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.simulation.environment.collision.player;

import ac.rook.core.math.BlockRange;
import ac.rook.core.simulation.branch.Branch;
import ac.rook.core.simulation.input.vertical.Jump;
import ac.rook.core.simulation.result.SimulationResult;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.change.prediction.GhostBlocks;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;

// a player who can only have swum in a fluid they placed, which the server may deny
public final class PlacedFluid {

    private final PacketWorld world;
    private final BlockRange blocks = new BlockRange();

    public PlacedFluid(PacketWorld world) {
        this.world = world;
    }

    public void tickSimulated(AxisAlignedBox start, SimulationResult result) {
        if (world.predictions().any() && maySwim(result) && !fluidOnServer(start)) {
            GhostBlocks ghostBlocks = world.predictions().ghostBlocks();
            ghostBlocks.jumpHeight(Jump.maxHeight(result.tick()));
            ghostBlocks.swim(start, swam(result));
        }
    }

    private static boolean maySwim(SimulationResult result) {
        for (int index = 0; index < result.branchCount(); index++) {
            Branch branch = result.branch(index);
            if (branch.fits() && (branch.inWater() || branch.inLava())) {
                return true;
            }
        }
        return false;
    }

    private static boolean swam(SimulationResult result) {
        if (result.fitted() == 0) {
            return false;
        }
        for (int index = 0; index < result.branchCount(); index++) {
            Branch branch = result.branch(index);
            if (branch.fits() && !branch.inWater() && !branch.inLava()) {
                return false;
            }
        }
        return result.checked();
    }

    private boolean fluidOnServer(AxisAlignedBox box) {
        if (BlockArea.tooLarge(box)) {
            return true;
        }
        blocks.set(box);
        while (blocks.next()) {
            if (world.serverMayHave(BlockKind.FLUID, blocks.x(), blocks.y(), blocks.z())) {
                return true;
            }
        }
        return false;
    }
}
