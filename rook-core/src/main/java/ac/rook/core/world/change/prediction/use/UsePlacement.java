/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.entity.TrackedEntity;
import ac.rook.core.entity.update.PossiblePosition;
import ac.rook.core.math.MutableBox;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.aim.eye.EyePositions;
import ac.rook.core.player.replica.inventory.slot.SlotContents;
import ac.rook.core.player.replica.movement.position.SentPosition;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockSummaries;
import ac.rook.core.world.block.BlockSummary;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.prediction.PredictedChange;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.geometry.shape.Shape;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockStates;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.entity.player.mode.GameMode;
import ac.rook.protocol.world.item.component.DataComponentType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

final class UsePlacement {

    private static final double HALF_WIDTH = 0.3F; // Player.STANDING_DIMENSIONS
    private static final double FLAT_HEIGHT = 0.6F; // Player.POSES, Pose.SWIMMING
    private static final double CROUCHING_HEIGHT = 1.5F;

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final Direction[] HORIZONTAL = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private final RookPlayer player;
    private final PacketWorld world;
    private final PlacedBlocks placedBlocks;
    private final EyePositions eyes;
    private final BlockStates states;
    private final MutableBox playerBox = MutableBox.empty();
    private final PossiblePosition entityAt = new PossiblePosition();
    private final List<TrackedEntity> near = new ArrayList<>();

    UsePlacement(RookPlayer player, PacketWorld world, PlacedBlocks placedBlocks, EyePositions eyes) {
        this.player = player;
        this.world = world;
        this.placedBlocks = placedBlocks;
        this.eyes = eyes;
        this.states = player.user().data().blockStates();
    }

    // BlockPlaceContext.getClickedPos
    public PredictedChange of(BlockPosition clicked, BlockPosition against, SlotContents hand) {
        List<BlockSummary> placeable = new ArrayList<>();
        boolean mayFillClicked = false;
        boolean mayFillAgainst = false;
        boolean tall = false;
        boolean wide = false;
        for (BlockSummary block : held(hand)) {
            boolean fitsClicked = fitsIn(clicked, block);
            boolean fitsAgainst = !extendsScaffolding(clicked, block) && fitsIn(against, block);
            if (fitsClicked || fitsAgainst) {
                placeable.add(block);
                mayFillClicked |= fitsClicked;
                mayFillAgainst |= fitsAgainst;
                tall |= block.fillsTwoCells() && block.needsFloor();
                wide |= block.fillsTwoCells() && !block.needsFloor();
            }
        }
        Box both = cell(clicked).minmax(cell(against));
        boolean againstReplaceable = mayBeReplaced(world.block(against.x(), against.y(), against.z()));
        Box changed = againstReplaceable ? both : cell(clicked);
        Box cells = mayFillClicked && mayFillAgainst ? both : cell(mayFillClicked ? clicked : against);
        if (wide) {
            cells = cells.inflate(1.0, 0.0, 1.0);
        }
        return PredictedChange.at(changed, tall ? cells.expandTowards(0.0, 1.0, 0.0) : cells, placeable);
    }

    List<BlockSummary> held(SlotContents hand) {
        return mayBuild(hand) ? placedBlocks.placedOn(hand) : List.of();
    }

    // ScaffoldingBlock.canBeReplaced
    private boolean extendsScaffolding(BlockPosition clicked, BlockSummary block) {
        return block.type().equals(BlockType.SCAFFOLDING)
                && world.block(clicked.x(), clicked.y(), clicked.z())
                        .is(BlockType.SCAFFOLDING)
                        .isTrue();
    }

    static Box cell(BlockPosition at) {
        return new Box(at.x(), at.y(), at.z(), at.x() + 1, at.y() + 1, at.z() + 1);
    }

    // Player.mayUseItemAt
    private boolean mayBuild(SlotContents hand) {
        boolean buildingRestricted = player.gameMode().is(GameMode.ADVENTURE).isTrue()
                || player.gameMode().is(GameMode.SPECTATOR).isTrue();
        return !buildingRestricted || hand.any(stack -> stack.has(DataComponentType.CAN_PLACE_ON));
    }

    private boolean fitsIn(BlockPosition cell, BlockSummary block) {
        return mayBeReplaced(world.block(cell.x(), cell.y(), cell.z()))
                && maySurvive(cell, block)
                && !blockedByPlayer(block, cell)
                && !blockedByEntity(block, cell);
    }

    // BlockBehaviour.canSurvive
    private boolean maySurvive(BlockPosition cell, BlockSummary block) {
        if (block.type().equals(BlockType.LADDER)) {
            return anyAdjacent(cell, HORIZONTAL, UsePlacement::mayHoldLadder);
        }
        return !block.needsFloor()
                || mayBe(world.block(cell.x(), cell.y() - 1, cell.z()), below -> !below.isAir())
                || block.type().equals(BlockType.SCAFFOLDING)
                        && anyAdjacent(
                                cell, DIRECTIONS, adjacent -> adjacent.type().equals(BlockType.SCAFFOLDING));
    }

    // LeavesBlock.getBlockSupportShape
    private static boolean mayHoldLadder(BlockState adjacent) {
        return !adjacent.isAir() && !adjacent.type().identifier().path().endsWith("_leaves");
    }

    private boolean anyAdjacent(BlockPosition cell, Direction[] sides, Predicate<BlockState> test) {
        for (Direction side : sides) {
            BlockPosition adjacent = cell.relative(side);
            if (mayBe(world.block(adjacent.x(), adjacent.y(), adjacent.z()), test)) {
                return true;
            }
        }
        return false;
    }

    static boolean mayBeReplaced(PossibleBlock block) {
        return mayBe(block, BlockSummaries::mayBeReplaced);
    }

    private static boolean mayBe(PossibleBlock block, Predicate<BlockState> test) {
        if (!(block instanceof PossibleBlock.Unknown(List<BlockSummary> oneOf)) || oneOf == null) {
            return block.matches(test).canBeTrue();
        }
        for (BlockSummary each : oneOf) {
            if (test.test(each.anyState())) {
                return true;
            }
        }
        return false;
    }

    private boolean blockedByPlayer(BlockSummary block, BlockPosition cell) {
        return player.vehicle().riding().isFalse() && blockedBy(playerBox(), block, cell) && eyes.putBack() == null;
    }

    private boolean blockedByEntity(BlockSummary block, BlockPosition cell) {
        near.clear();
        player.entities().near(cell(cell), near);
        for (TrackedEntity entity : near) {
            boolean blocksBuilding = entity.attackable() || entity.boatOrMinecart(); // Entity.blocksBuilding
            boolean certainlyThere =
                    entity.present().isTrue() && entity.spectator().isFalse();
            PossiblePosition certain = blocksBuilding && certainlyThere
                    ? entity.certainBox(player.ticks().count() + 1, entityAt)
                    : null;
            if (certain != null
                    && !certain.inflate(-SentPosition.THRESHOLD).isInverted()
                    && blockedBy(certain.toBox(), block, cell)) {
                return true;
            }
        }
        return false;
    }

    // BlockItem.canPlace, Level.isUnobstructed
    private boolean blockedBy(AxisAlignedBox certain, BlockSummary block, BlockPosition cell) {
        if (!block.mayCollideWith(certain, cell.x(), cell.y(), cell.z())) {
            return false;
        }
        for (BlockState state : states.states(block.type())) {
            if (!intersects(certain, state.collisionShape(), cell)) {
                return false;
            }
        }
        return true;
    }

    private static boolean intersects(AxisAlignedBox certain, Shape collider, BlockPosition cell) {
        if (collider == null) {
            return false;
        }
        List<Box> boxes = collider.boxes();
        for (Box box : boxes) {
            boolean intersects = certain.intersects(
                    cell.x() + box.minX(),
                    cell.y() + box.minY(),
                    cell.z() + box.minZ(),
                    cell.x() + box.maxX(),
                    cell.y() + box.maxY(),
                    cell.z() + box.maxZ());
            if (intersects) {
                return true;
            }
        }
        return false;
    }

    private MutableBox playerBox() {
        double x = player.positions().startX();
        double y = player.positions().startY();
        double z = player.positions().startZ();
        double scale = player.attributes().appliedScale().min();
        double halfWidth = HALF_WIDTH * scale - SentPosition.THRESHOLD;
        double height = player.trackers().simulation().mayBeFlat() ? FLAT_HEIGHT : CROUCHING_HEIGHT;
        return playerBox.set(
                x - halfWidth,
                y + SentPosition.THRESHOLD,
                z - halfWidth,
                x + halfWidth,
                y + height * scale - SentPosition.THRESHOLD,
                z + halfWidth);
    }
}
