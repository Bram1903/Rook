/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.collision.shape.ServerColliders;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.registry.Registries;
import ac.rook.protocol.release.Protocol;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockTags;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.level.material.Fluid;
import ac.rook.protocol.world.level.material.FluidState;
import lombok.Getter;
import org.jspecify.annotations.Nullable;

// what the blocks around a player do to its motion, as the server sent them
public final class ServerSurroundings {

    private static final double AFFECTS_MOVEMENT = 0.500001F; // Entity.getBlockPosBelowThatAffectsMyMovement
    private static final double LANDED_ON = 0.2F; // Entity.getOnPosLegacy
    private static final double SUPPORTS = 1.0E-6; // Entity.checkSupportingBlock
    private static final double INSIDE_FLUID = 0.001; // Entity.updateFluidHeightAndDoFluidPushing
    private static final double INSIDE_BLOCK = 1.0E-5F; // Entity.checkInsideBlocks

    private final PacketWorld world;
    private final boolean restitutesMovement;

    @Getter
    private final ServerColliders colliders;

    private final BlockRange blocks = new BlockRange();
    private final MutableBox region = MutableBox.empty();
    private int supportX;
    private int supportZ;

    @Getter
    private double waterHeight;

    @Getter
    private double lavaHeight;

    public ServerSurroundings(PacketWorld world, Protocol protocol) {
        this.world = world;
        this.restitutesMovement = protocol.isAtLeast(Release.V26_2);
        this.colliders = new ServerColliders(world);
    }

    // Entity.checkSupportingBlock, among the colliders collected last
    public void findSupport(AxisAlignedBox box, double x, double y, double z) {
        supportX = BlockPosition.floor(x);
        supportZ = BlockPosition.floor(z);
        double nearest = Double.POSITIVE_INFINITY;
        for (Box part : colliders.boxes()) {
            if (part.intersects(box.minX(), box.minY() - SUPPORTS, box.minZ(), box.maxX(), box.minY(), box.maxZ())) {
                int partX = BlockPosition.floor((part.minX() + part.maxX()) / 2.0);
                int partY = BlockPosition.floor((part.minY() + part.maxY()) / 2.0);
                int partZ = BlockPosition.floor((part.minZ() + part.maxZ()) / 2.0);
                double distance = square(partX + 0.5 - x) + square(partY + 0.5 - y) + square(partZ + 0.5 - z);
                if (distance < nearest) {
                    nearest = distance;
                    supportX = partX;
                    supportZ = partZ;
                }
            }
        }
    }

    public float friction(double y) {
        BlockState below = blockAt(supportX, y - AFFECTS_MOVEMENT, supportZ);
        return below == null ? BlockFactors.DEFAULT_FRICTION : below.friction();
    }

    // Entity.getBlockSpeedFactor
    public float speedFactor(double x, double y, double z) {
        BlockState feet = blockAt(BlockPosition.floor(x), y, BlockPosition.floor(z));
        if (feet != null && feet.speedFactor() != 1.0F) {
            return feet.speedFactor();
        }
        BlockState below = blockAt(supportX, y - AFFECTS_MOVEMENT, supportZ);
        return below == null ? 1.0F : below.speedFactor();
    }

    public float bounce(double y) {
        BlockState below = blockAt(supportX, y - LANDED_ON, supportZ);
        return below == null ? 0.0F : BlockFactors.bounce(below, restitutesMovement);
    }

    public boolean onSlime(double y) {
        BlockState below = blockAt(supportX, y - LANDED_ON, supportZ);
        return below != null && BlockType.SLIME_BLOCK.equals(below.type());
    }

    // LivingEntity.onClimbable
    public boolean climbable(double x, double y, double z) {
        BlockState feet = blockAt(BlockPosition.floor(x), y, BlockPosition.floor(z));
        return feet != null
                && world.data()
                        .registry(Registries.BLOCK)
                        .tag(BlockTags.CLIMBABLE)
                        .contains(feet.type());
    }

    public boolean inCobweb(AxisAlignedBox box) {
        blocks.set(region.set(box).deflate(INSIDE_BLOCK));
        while (blocks.next()) {
            BlockState state = blockAt(blocks.x(), blocks.y(), blocks.z());
            if (state != null && BlockType.COBWEB.equals(state.type())) {
                return true;
            }
        }
        return false;
    }

    public void findFluids(AxisAlignedBox box) {
        waterHeight = 0.0;
        lavaHeight = 0.0;
        blocks.set(region.set(box).deflate(INSIDE_FLUID));
        while (blocks.next()) {
            BlockState state = blockAt(blocks.x(), blocks.y(), blocks.z());
            if (state != null && !state.fluidState().isEmpty()) {
                addFluid(state.fluidState());
            }
        }
    }

    // FlowingFluid.getHeight
    private void addFluid(FluidState fluid) {
        BlockState above = blockAt(blocks.x(), blocks.y() + 1.0, blocks.z());
        boolean lava = isLava(fluid);
        boolean full = above != null && !above.fluidState().isEmpty() && isLava(above.fluidState()) == lava;
        double height = blocks.y() + (full ? 1.0 : fluid.ownHeight()) - region.minY();
        if (lava) {
            lavaHeight = Math.max(lavaHeight, height);
        } else {
            waterHeight = Math.max(waterHeight, height);
        }
    }

    private static boolean isLava(FluidState fluid) {
        return Fluid.LAVA.equals(fluid.type());
    }

    private @Nullable BlockState blockAt(int x, double y, int z) {
        return world.serverBlock(x, BlockPosition.floor(y), z) instanceof PossibleBlock.Certain(BlockState state)
                ? state
                : null;
    }

    private static double square(double value) {
        return value * value;
    }
}
