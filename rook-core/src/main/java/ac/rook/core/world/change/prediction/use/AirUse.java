/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.BlockRange;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.eye.EyePositions;
import ac.rook.core.ray.Ray;
import ac.rook.core.ray.block.BlockOutline;
import ac.rook.core.ray.block.RayBlockRange;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.PredictedChange;
import ac.rook.core.world.change.prediction.Predictions;
import ac.rook.protocol.geometry.rotation.Sine;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.Attribute;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class AirUse {
    // a use looks at 128 blocks at most where the eyes are known, and a client clicks a few times in a tick
    private static final long MAX_BLOCKS_A_TICK = 4_096;
    private static final double SOURCE_HEIGHT = 8.0 / 9.0; // FlowingFluid.getShape, lower than any source

    private final RookPlayer player;
    private final PacketWorld world;
    private final Predictions predictions;
    private final PlacedBlocks placedBlocks;
    private final EyePositions eyes;
    private final Ray ray;
    private final BucketResync resync;
    private final BlockOutline outline;
    private final RayBlockRange rayBlockRange = new RayBlockRange();
    private final PossiblePosition cell = new PossiblePosition();
    private final Set<ItemType> mayLeave = new LinkedHashSet<>();
    private long tick;
    private long blocksThisTick;

    AirUse(RookPlayer player, PacketWorld world, PlacedBlocks placedBlocks, EyePositions eyes, BucketResync resync) {
        this.player = player;
        this.world = world;
        this.predictions = world.predictions();
        this.placedBlocks = placedBlocks;
        this.eyes = eyes;
        this.ray = new Ray(Sine.of(player.user().protocol()));
        this.outline = new BlockOutline(world.moving());
        this.resync = resync;
    }

    // Item.getPlayerPOVHitResult
    public void useItem(UseItem packet) {
        mayLeave.clear();
        List<BlockSummary> placed = placedBlocks.placedInAir(player.inventory().itemInHand(packet.hand()));
        if (placed.isEmpty() || predictions.full()) {
            return;
        }
        eyes.applyTo(ray.eyes(), player.ticks().count() + 1);
        ray.look(packet.rotation().pitch(), packet.rotation().yaw());
        double range = player.attributes().max(Attribute.BLOCK_INTERACTION_RANGE);
        if (!mayLook(range)) {
            return;
        }
        pickUp(placed.stream().filter(AirUse::isAir).toList(), range, packet.sequence());
        place(placed.stream().filter(block -> !isAir(block)).toList(), range, packet.sequence());
    }

    // BucketItem.use empties only the block its look meets
    private void pickUp(List<BlockSummary> air, double range, int sequence) {
        Box hit = air.isEmpty() ? null : blocksInLook(range, true);
        if (hit != null) {
            predictions.predict(hit.inflate(1.0), sequence, PredictedChange.alongLook(hit, air));
        }
    }

    // and pours into it or beside it, with a look that passes through fluids
    private void place(List<BlockSummary> placed, double range, int sequence) {
        Box hit = placed.isEmpty() ? null : blocksInLook(range, placed.stream().anyMatch(PredictedChange::isOnWater));
        if (hit != null) {
            Box cells = hit.inflate(1.0);
            predictions.predict(cells, sequence, PredictedChange.alongLook(cells, placed));
            mayLeave.add(ItemType.BUCKET);
        }
    }

    // each use walks the blocks its look may pass, so a flood of uses in one tick is predicted up to a number of blocks
    private boolean mayLook(double range) {
        long now = player.ticks().count();
        if (now != tick) {
            tick = now;
            blocksThisTick = 0;
        }
        if (blocksThisTick >= MAX_BLOCKS_A_TICK) {
            return false;
        }
        for (int eye = 0; eye < ray.eyes().count(); eye++) {
            blocksThisTick += rayBlockRange.of(ray, ray.eyes().at(eye), range).size();
        }
        return true;
    }

    // the buckets the last BucketItem.use may leave in the hand
    public Set<ItemType> mayLeave() {
        return mayLeave;
    }

    private static boolean isAir(BlockSummary placed) {
        return placed.type().equals(BlockType.AIR);
    }

    private @Nullable Box blocksInLook(double range, boolean stopsAtSource) {
        double farthest = certainStop(range, stopsAtSource);
        Box hit = null;
        for (int eye = 0; eye < ray.eyes().count(); eye++) {
            BlockRange blocks = rayBlockRange.of(ray, ray.eyes().at(eye), range);
            while (blocks.next()) {
                int x = blocks.x();
                int y = blocks.y();
                int z = blocks.z();
                cell.set(x, y, z, x + 1.0, y + 1.0, z + 1.0);
                if (ray.nearest(cell, 0.0) <= farthest && mayStopLook(x, y, z, stopsAtSource)) {
                    Box block = new Box(x, y, z, x + 1.0, y + 1.0, z + 1.0);
                    hit = hit == null ? block : hit.minmax(block);
                    fill(x, y, z);
                    resend(x, y, z, stopsAtSource);
                }
            }
        }
        return hit;
    }

    private void resend(int x, int y, int z, boolean pickUp) {
        if (pickUp) {
            resync.pickUp(x, y, z);
        } else {
            resync.pour(x, y, z);
        }
    }

    // BucketPickup.pickupBlock
    private void fill(int x, int y, int z) {
        if (mayHaveSource(BlockType.WATER, x, y, z)) {
            mayLeave.add(ItemType.WATER_BUCKET);
        }
        if (mayHaveSource(BlockType.LAVA, x, y, z)) {
            mayLeave.add(ItemType.LAVA_BUCKET);
        }
        if (world.serverBlock(x, y, z).is(BlockType.POWDER_SNOW).canBeTrue()) {
            mayLeave.add(ItemType.POWDER_SNOW_BUCKET);
        }
    }

    private boolean mayHaveSource(int x, int y, int z) {
        return mayHaveSource(BlockType.WATER, x, y, z) || mayHaveSource(BlockType.LAVA, x, y, z);
    }

    // one the server sent, or one the client poured itself
    private boolean mayHaveSource(BlockType liquid, int x, int y, int z) {
        Fluid fluid = liquid.equals(BlockType.LAVA) ? Fluid.LAVA : Fluid.WATER;
        return world.serverBlock(x, y, z)
                        .matches(state -> hasSource(state)
                                && fluid.equals(state.fluidState().type()))
                        .canBeTrue()
                || world.block(x, y, z).is(liquid).canBeTrue();
    }

    private double certainStop(double range, boolean stopsAtSource) {
        double farthest = range;
        for (int eye = 0; eye < ray.eyes().count(); eye++) {
            BlockRange blocks = rayBlockRange.of(ray, ray.eyes().at(eye), range);
            while (blocks.next()) {
                farthest = Math.min(farthest, certainStop(blocks.x(), blocks.y(), blocks.z(), stopsAtSource));
            }
        }
        return farthest;
    }

    private double certainStop(int x, int y, int z, boolean stopsAtSource) {
        if (!(world.block(x, y, z) instanceof PossibleBlock.Certain(BlockState state))) {
            return Ray.NO_HIT;
        }
        boolean source = stopsAtSource && hasSource(state);
        cell.set(x, y, z, x + 1.0, y + SOURCE_HEIGHT, z + 1.0);
        double farthest = 0.0;
        for (int eye = 0; eye < ray.eyes().count(); eye++) {
            double atBlock =
                    state.outlineShape() == null ? Ray.NO_HIT : outline.certainDistance(ray, eye, state, x, y, z);
            double atSource = source ? ray.certainBlockDistance(eye, cell) : Ray.NO_HIT;
            farthest = Math.max(farthest, Math.min(atBlock, atSource));
        }
        return farthest;
    }

    // a block placed in the air is left out, or each would reach one block farther than the last
    private boolean mayStopLook(int x, int y, int z, boolean stopsAtSource) {
        PossibleBlock sent = world.serverBlock(x, y, z);
        return stopsAtSource && mayHaveSource(x, y, z)
                || !BlockOutline.certainlyEmpty(sent)
                || predictions.placements().mayBeClickedAt(x, y, z);
    }

    private static boolean hasSource(BlockState state) {
        return state.fluidState().isSource();
    }
}
