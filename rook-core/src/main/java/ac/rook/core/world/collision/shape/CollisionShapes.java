/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.collision.shape;

import ac.rook.core.math.BlockRange;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.state.TriState;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.query.BlockArea;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.layout.Offset;

import java.util.List;
import java.util.Set;

public final class CollisionShapes {

    private static final Set<BlockType> FLUIDS =
            Set.of(BlockType.WATER, BlockType.LAVA); // LiquidBlock.getCollisionShape

    // EntityCollisionContext
    private static final Set<BlockType> SHAPED_BY_ENTITY = Set.of(BlockType.POWDER_SNOW, BlockType.SCAFFOLDING);

    private static final Shape NONE = Shape.of(List.of());
    private static final Shape SCAFFOLDING = Shape.of( // ScaffoldingBlock, SHAPE_UNSTABLE_BOTTOM is lower
            List.of(
                    new Box(0.0, 0.0, 0.0, 1.0, 0.125, 1.0),
                    Shape.FULL_BLOCK.boxes().getFirst()));

    public static final double PRECISION = 1.0E-7; // VoxelShape.collideX
    private static final double TOUCH = 2.0 * SentPosition.THRESHOLD; // beside a wall, with what an unsent move hides
    static final double SHAFT = 0.25; // PistonHeadBlock.SHAPES
    private static final double LINES = 8.0; // Shapes.findBits cuts a shape that is no full block into up to 8 parts

    private final BlockRange blocks = new BlockRange();
    private final BlockRange adjacentBlocks = new BlockRange();
    private final MutableBox below = MutableBox.empty();
    private final MutableBox adjacent = MutableBox.empty();
    private final MutableBox inside = MutableBox.empty();
    private final Contact supports = this::supports;

    public static List<Box> boxes(BlockState state) {
        if (isFluid(state)) {
            return List.of();
        }
        Shape shape = state.collisionShape();
        return (shape != null ? shape : Shape.FULL_BLOCK).boxes();
    }

    public TriState collides(PacketWorld world, MutableBox box) {
        return collides(world, box, CollisionShapes::collides);
    }

    public TriState supports(PacketWorld world, MutableBox under) {
        if (fullBlockSupports(world, under)) {
            return TriState.TRUE;
        }
        return collides(world, under, supports);
    }

    private TriState collides(PacketWorld world, MutableBox box, Contact contact) {
        adjacent.set(box).inflate(SHAFT);
        adjacent.set(
                adjacent.minX(), box.minY() - 1.0, adjacent.minZ(), adjacent.maxX(), adjacent.maxY(), adjacent.maxZ());
        if (mayHave(world, adjacent, BlockKind.SHAPED)) {
            return mayHaveCollider(world, box)
                    ? collides(world, box, PacketWorld::block, contact)
                    : collidesLarge(world, box, PacketWorld::block, contact);
        }
        // a full block reaches into no other
        if (!mayHave(world, box, BlockKind.COLLIDER)) {
            return TriState.FALSE;
        }
        return BlockArea.tooLarge(box)
                ? TriState.UNKNOWN
                : collides(world, box, blocks.set(box), PacketWorld::block, contact);
    }

    private static boolean fullBlockSupports(PacketWorld world, MutableBox under) {
        double top = under.maxY();
        int y = (int) top - 1;
        if (y + 1 != top) {
            return false;
        }
        PossibleBlock block =
                world.block(BlockPosition.floor(under.centerX()), y, BlockPosition.floor(under.centerZ()));
        return block instanceof PossibleBlock.Certain(BlockState state)
                && Shape.FULL_BLOCK.equals(state.collisionShape());
    }

    public TriState supportsOnServer(PacketWorld world, MutableBox under) {
        return collides(world, under, PacketWorld::serverBlock, supports);
    }

    public TriState collidesOnServer(PacketWorld world, MutableBox box) {
        return collides(world, box, PacketWorld::serverBlock, CollisionShapes::collides);
    }

    public TriState collidesBeforeAck(PacketWorld world, MutableBox box) {
        return collides(world, box, PacketWorld::blockBeforeAck, CollisionShapes::collides);
    }

    public boolean entered(PacketWorld world, MutableBox before, MutableBox now) {
        blocks.set(now).withBlocksBelow();
        while (blocks.next()) {
            PossibleBlock block = world.block(blocks.x(), blocks.y(), blocks.z());
            if (isIn(world, block, now)
                    && collides(world, block, blocks.x(), blocks.y(), blocks.z(), before)
                            .isFalse()) {
                return true;
            }
        }
        return false;
    }

    private boolean isIn(PacketWorld world, PossibleBlock block, MutableBox box) {
        TriState collides = collides(world, block, blocks.x(), blocks.y(), blocks.z(), box);
        return collides.isTrue()
                || collides.isUnknown() && block instanceof PossibleBlock.Unknown unknown && unknown.isFullBlock();
    }

    public double maxTopOnServer(PacketWorld world, MutableBox box) {
        double maxTop = Double.NaN;
        blocks.set(box).withBlocksBelow();
        while (blocks.next()) {
            PossibleBlock block = world.serverBlock(blocks.x(), blocks.y(), blocks.z());
            maxTop = higher(maxTop, top(world, block, blocks.x(), blocks.y(), blocks.z(), box));
        }
        return Double.isNaN(maxTop) ? maxTop : Math.min(maxTop, box.maxY());
    }

    private TriState collides(PacketWorld world, MutableBox box, BlockRead read, Contact contact) {
        if (BlockArea.tooLarge(box)) {
            return TriState.UNKNOWN;
        }
        TriState found = collides(world, box, blocks.set(box).withBlocksBelow(), read, contact);
        return found.isTrue() ? found : found.or(collidesLarge(world, box, read, contact));
    }

    private static TriState collides(
            PacketWorld world, MutableBox box, BlockRange blocks, BlockRead read, Contact contact) {
        boolean unknown = false;
        while (blocks.next()) {
            PossibleBlock block = read.at(world, blocks.x(), blocks.y(), blocks.z());
            TriState collides = collides(world, block, blocks.x(), blocks.y(), blocks.z(), box, contact);
            if (collides.isTrue()) {
                return TriState.TRUE;
            }
            unknown |= collides.isUnknown();
        }
        return unknown ? TriState.UNKNOWN : TriState.FALSE;
    }

    // BlockCollisions also reads the block beside the box where BlockStateBase.hasLargeCollisionShape
    private TriState collidesLarge(PacketWorld world, MutableBox box, BlockRead read, Contact contact) {
        adjacent.set(box).inflate(SHAFT);
        if (!mayHave(world, adjacent, BlockKind.LARGE)) {
            return TriState.FALSE;
        }
        if (BlockArea.tooLarge(adjacent)) {
            return TriState.UNKNOWN;
        }
        TriState found = TriState.FALSE;
        blocks.set(box).withBlocksBelow();
        adjacentBlocks.set(adjacent);
        while (adjacentBlocks.next() && !found.isTrue()) {
            if (!blocks.contains(adjacentBlocks.x(), adjacentBlocks.y(), adjacentBlocks.z())) {
                PossibleBlock block = read.at(world, adjacentBlocks.x(), adjacentBlocks.y(), adjacentBlocks.z());
                found = found.or(collidesLarge(
                        world, block, adjacentBlocks.x(), adjacentBlocks.y(), adjacentBlocks.z(), box, contact));
            }
        }
        return found;
    }

    private static TriState collidesLarge(
            PacketWorld world, PossibleBlock block, int x, int y, int z, MutableBox box, Contact contact) {
        boolean anyBlock = block instanceof PossibleBlock.Unknown unknown && unknown.mayBeAnyBlock();
        return !anyBlock && block.isOneOf(BlockKinds.LARGE).canBeTrue()
                ? collides(world, block, x, y, z, box, contact)
                : TriState.FALSE;
    }

    private boolean mayHaveCollider(PacketWorld world, MutableBox box) {
        if (mayHave(world, box, BlockKind.COLLIDER)) {
            return true;
        }
        below.set(box.minX(), box.minY() - 1.0, box.minZ(), box.maxX(), box.minY(), box.maxZ());
        return mayHave(world, below, BlockKind.SHAPED);
    }

    private boolean mayHave(PacketWorld world, MutableBox box, BlockKind kind) {
        return world.query()
                .box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                .containsAny(kind)
                .result()
                .canBeTrue();
    }

    private static TriState collides(
            PacketWorld world, PossibleBlock block, int x, int y, int z, MutableBox box, Contact contact) {
        return switch (block) {
            case PossibleBlock.Certain(BlockState state) -> contact.of(world, state, x, y, z, box);
            case PossibleBlock.Either(BlockState first, BlockState second) ->
                TriState.oneOf(contact.of(world, first, x, y, z, box), contact.of(world, second, x, y, z, box));
            case PossibleBlock.Unknown unknown -> mayCollide(unknown, x, y, z, box) ? TriState.UNKNOWN : TriState.FALSE;
        };
    }

    public static TriState collides(PacketWorld world, PossibleBlock block, int x, int y, int z, MutableBox box) {
        return collides(world, block, x, y, z, box, CollisionShapes::collides);
    }

    static boolean mayCollide(PossibleBlock.Unknown unknown, int x, int y, int z, MutableBox box) {
        List<BlockSummary> oneOf = unknown.oneOf();
        if (oneOf == null) {
            return true;
        }
        for (int index = 0; index < oneOf.size(); index++) {
            if (oneOf.get(index).mayCollideWith(box, x, y, z)) {
                return true;
            }
        }
        return false;
    }

    static TriState collides(PacketWorld world, BlockState state, int x, int y, int z, MutableBox box) {
        if (movedByPiston(state)) {
            return TriState.UNKNOWN;
        }
        boolean collides = !Double.isNaN(top(world, state, x, y, z, box));
        return collides && shapedByEntity(state) ? TriState.UNKNOWN : TriState.of(collides);
    }

    // VoxelShape.collideX: a collider that ends at the feet, or a line of its shape there while the player is inside it
    private TriState supports(PacketWorld world, BlockState state, int x, int y, int z, MutableBox box) {
        TriState collides = collides(world, state, x, y, z, box);
        if (collides.isFalse() || movedByPiston(state) || endsAtFeet(world, state, x, y, z, box)) {
            return collides;
        }
        Shape shape = state.collisionShape();
        boolean onLine = shape != null && !shape.equals(Shape.FULL_BLOCK) && onLine(shape, box.maxY() - y);
        return onLine
                        && collides(world, state, x, y, z, inside.set(box).deflate(TOUCH, 0.0, TOUCH))
                                .canBeTrue()
                ? TriState.UNKNOWN
                : TriState.FALSE;
    }

    // VoxelShape.getCoords, where Shapes.or keeps the edges of every box
    private static boolean onLine(Shape shape, double height) {
        if (Math.abs(height * LINES - Math.rint(height * LINES)) < PRECISION * LINES) {
            return true;
        }
        for (Box part : shape.boxes()) {
            if (Math.abs(height - part.minY()) < PRECISION || Math.abs(height - part.maxY()) < PRECISION) {
                return true;
            }
        }
        return false;
    }

    private static boolean endsAtFeet(PacketWorld world, BlockState state, int x, int y, int z, MutableBox box) {
        return !Double.isNaN(top(world, state, x, y, z, box, box.maxY() + SentPosition.THRESHOLD));
    }

    private static double top(PacketWorld world, PossibleBlock block, int x, int y, int z, MutableBox box) {
        return switch (block) {
            case PossibleBlock.Certain(BlockState state) -> top(world, state, x, y, z, box);
            case PossibleBlock.Either(BlockState first, BlockState second) ->
                higher(top(world, first, x, y, z, box), top(world, second, x, y, z, box));
            case PossibleBlock.Unknown unknown -> mayCollide(unknown, x, y, z, box) ? y + 1.0 : Double.NaN;
        };
    }

    private static double top(PacketWorld world, BlockState state, int x, int y, int z, MutableBox box) {
        return top(world, state, x, y, z, box, Double.POSITIVE_INFINITY);
    }

    private static double top(
            PacketWorld world, BlockState state, int x, int y, int z, MutableBox box, double highest) {
        Shape shape = maxShape(world, state);
        if (shape.isEmpty()) {
            return Double.NaN;
        }
        Offset offset = state.offset();
        boolean moved = offset != null && offset.movesCollisionShape();
        double offsetX = x + (moved ? offset.x(x, z) : 0.0);
        double offsetY = y + (moved ? offset.y(x, z) : 0.0);
        double offsetZ = z + (moved ? offset.z(x, z) : 0.0);
        double maxTop = Double.NaN;
        List<Box> boxes = shape.boxes();
        for (int index = 0; index < boxes.size(); index++) {
            Box part = boxes.get(index);
            if (offsetY + part.maxY() <= highest
                    && box.intersects(
                            offsetX + part.minX(),
                            offsetY + part.minY(),
                            offsetZ + part.minZ(),
                            offsetX + part.maxX(),
                            offsetY + part.maxY(),
                            offsetZ + part.maxZ())) {
                maxTop = higher(maxTop, offsetY + part.maxY());
            }
        }
        return maxTop;
    }

    // each of these three has no shape of its own
    private static boolean isFluid(BlockState state) {
        return state.collisionShape() == null && FLUIDS.contains(state.type());
    }

    private static boolean shapedByEntity(BlockState state) {
        return state.collisionShape() == null && SHAPED_BY_ENTITY.contains(state.type());
    }

    private static boolean movedByPiston(BlockState state) {
        return state.collisionShape() == null && state.type().equals(BlockType.MOVING_PISTON);
    }

    static Shape maxShape(PacketWorld world, BlockState state) {
        Shape shape = state.collisionShape();
        if (shape != null) {
            return shape;
        }
        if (isFluid(state)) {
            return NONE;
        }
        if (state.type().equals(BlockType.POWDER_SNOW)) {
            return world.powderSnow().maxShape();
        }
        if (state.type().equals(BlockType.SCAFFOLDING)) {
            return SCAFFOLDING;
        }
        return Shape.FULL_BLOCK;
    }

    public static double higher(double first, double second) {
        if (Double.isNaN(first)) {
            return second;
        }
        return Double.isNaN(second) ? first : Math.max(first, second);
    }

    @FunctionalInterface
    private interface Contact {

        TriState of(PacketWorld world, BlockState state, int x, int y, int z, MutableBox box);
    }

    @FunctionalInterface
    private interface BlockRead {

        PossibleBlock at(PacketWorld world, int x, int y, int z);
    }
}
