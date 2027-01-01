/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.action.aim.pick;

import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.BlockRange;
import ac.rook.core.math.ViewVector;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.ray.Ray;
import ac.rook.core.ray.block.BlockOutline;
import ac.rook.core.ray.block.BlockTraversal;
import ac.rook.core.ray.block.BlockWall;
import ac.rook.core.ray.block.RayBlockRange;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.world.block.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

// BlockGetter.clip: the first block every point of an eye certainly meets, or the blocks that stop them all together
final class FirstBlock {

    private static final double MAX_WALL_DISTANCE = 8.0;

    private final BlockWall blockWall = new BlockWall();
    private final RayBlockRange rayBlockRange = new RayBlockRange();
    private final PossiblePosition eyeBefore = new PossiblePosition();
    private final List<BlockPosition> partlyHit = new ArrayList<>();
    private boolean walked;
    private double distance;
    private int x;
    private int y;
    private int z;
    private @Nullable BlockState state;

    void clear() {
        walked = false;
    }

    void walk(PacketWorld world, BlockOutline outline, BlockTraversal traversal, Ray ray, int eye, double range) {
        if (walked) {
            return;
        }
        walked = true;
        clearHit();
        traversal.start(ray, eye, range);
        while (state == null && traversal.next()) {
            x = traversal.x();
            y = traversal.y();
            z = traversal.z();
            PossibleBlock block = world.block(x, y, z);
            distance = certainDistance(world, outline, ray, eye, block);
            state = distance < range ? anyState(block) : null;
            if (state == null && outline.nearest(ray, eye, block, x, y, z) < range) {
                partlyHit.add(new BlockPosition(x, y, z));
            }
        }
        distance = state == null ? Ray.NO_HIT : distance;
        if (!partlyHit.isEmpty()) {
            findWall(world, ray, ray.eyes().at(eye), Math.min(range, MAX_WALL_DISTANCE));
        }
    }

    // eyes far apart have too many blocks between them, so only those that may meet the target count
    void walkTo(PossiblePosition target, PacketWorld world, Ray ray, int eye, double range) {
        clearHit();
        double within = Math.min(range, MAX_WALL_DISTANCE);
        findWall(world, ray, ray.eyeBefore(target, eye, eyeBefore, within), within);
    }

    private void clearHit() {
        state = null;
        distance = Ray.NO_HIT;
        blockWall.clear();
        partlyHit.clear();
    }

    private double certainDistance(PacketWorld world, BlockOutline outline, Ray ray, int eye, PossibleBlock block) {
        if (block instanceof PossibleBlock.Certain(BlockState certain) && certain.outlineShape() != null) {
            return outline.certainDistance(ray, eye, certain, x, y, z);
        }
        return outline.certainDistance(ray, eye, world.certainOutline(block, x, y, z), x, y, z);
    }

    private static @Nullable BlockState anyState(PossibleBlock block) {
        return switch (block) {
            case PossibleBlock.Certain(BlockState state) -> state;
            case PossibleBlock.Either(BlockState first, BlockState _) -> first;
            case PossibleBlock.Unknown(List<BlockSummary> oneOf) ->
                oneOf == null ? null : oneOf.getFirst().anyState();
        };
    }

    private void findWall(PacketWorld world, Ray ray, PossiblePosition eye, double within) {
        BlockRange blocks = rayBlockRange.of(ray, eye, within);
        while (blocks.next()) {
            int blockX = blocks.x();
            int blockY = blocks.y();
            int blockZ = blocks.z();
            PossibleBlock block = world.block(blockX, blockY, blockZ);
            blockWall.add(world.certainOutline(block, blockX, blockY, blockZ), blockX, blockY, blockZ);
        }
        double wallDistance = blockWall.certainDistance(ray, eye);
        if (wallDistance >= Math.min(within, distance)) {
            blockWall.clear();
            return;
        }
        BlockPosition first = blockWall.blocks().getFirst();
        distance = wallDistance;
        state = anyState(world.block(first.x(), first.y(), first.z()));
    }

    boolean at(int atX, int atY, int atZ) {
        List<BlockPosition> wall = blockWall.blocks();
        return wall.isEmpty() ? x == atX && y == atY && z == atZ : wall.contains(new BlockPosition(atX, atY, atZ));
    }

    boolean certainly(double range, Predicate<BlockPosition> condition) {
        if (before(range) == null) {
            return false;
        }
        List<BlockPosition> wall = blockWall.blocks();
        return all(partlyHit, condition)
                && all(wall, condition)
                && (!wall.isEmpty() || condition.test(new BlockPosition(x, y, z)));
    }

    // the walk starts at one corner of the eye, and a look past the edge of a block may meet it from another
    boolean mayStopBefore(PacketWorld world, BlockOutline outline, Ray ray, int eye, Predicate<BlockPosition> block) {
        BlockRange blocks = rayBlockRange.of(ray, ray.eyes().at(eye), distance);
        while (blocks.next()) {
            PossibleBlock at = world.block(blocks.x(), blocks.y(), blocks.z());
            if (outline.nearest(ray, eye, at, blocks.x(), blocks.y(), blocks.z()) < distance
                    && block.test(new BlockPosition(blocks.x(), blocks.y(), blocks.z()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean all(List<BlockPosition> blocks, Predicate<BlockPosition> condition) {
        for (int index = 0; index < blocks.size(); index++) {
            if (!condition.test(blocks.get(index))) {
                return false;
            }
        }
        return true;
    }

    @Nullable
    BlockState before(double target) {
        return distance < target ? state : null;
    }

    // a block on the near side of all of the target stops the look first, however far apart the eyes may be
    @Nullable
    BlockState before(double targetDistance, PossiblePosition target, ViewVector look) {
        return state != null && liesBefore(target, look) ? state : before(targetDistance);
    }

    private boolean liesBefore(PossiblePosition target, ViewVector look) {
        List<BlockPosition> wall = blockWall.blocks();
        for (int index = 0; index < wall.size(); index++) {
            BlockPosition block = wall.get(index);
            if (!liesBefore(block.x(), block.y(), block.z(), target, look)) {
                return false;
            }
        }
        return !wall.isEmpty() || liesBefore(x, y, z, target, look);
    }

    private static boolean liesBefore(int x, int y, int z, PossiblePosition target, ViewVector look) {
        return liesBefore(x, target.minX(), target.maxX(), look.x())
                || liesBefore(y, target.minY(), target.maxY(), look.y())
                || liesBefore(z, target.minZ(), target.maxZ(), look.z());
    }

    private static boolean liesBefore(int block, double targetMin, double targetMax, double look) {
        double min = targetMin + SentPosition.THRESHOLD;
        double max = targetMax - SentPosition.THRESHOLD;
        return look > 0.0 && block + 1.0 <= min || look < 0.0 && block >= max;
    }
}
