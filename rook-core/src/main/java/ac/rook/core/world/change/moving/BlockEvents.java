/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.moving;

import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKind;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.block.PossibleBlock;
import ac.rook.core.world.change.ShapeUpdates;
import ac.rook.core.world.query.WorldQuery;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.Box;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockEvent;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.BlockType;
import ac.rook.protocol.world.block.property.BlockProperty;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class BlockEvents {

    private static final List<BlockType> PISTONS = List.of(BlockType.PISTON, BlockType.STICKY_PISTON);
    private static final Direction[] DIRECTIONS = Direction.values();
    private static final int EXTEND = 0; // PistonBaseBlock.triggerEvent, b0

    private static final int PUSH_REACH = 13; // PistonStructureResolver.MAX_PUSH_DEPTH, 12 blocks pushed one ahead
    private static final int PULL_REACH = 2; // PistonBaseBlock.triggerEvent, pos.relative(direction, 2)

    private static final int MAX_PUSHED = 12; // PistonStructureResolver.MAX_PUSH_DEPTH
    private static final int MAX_STUCK = 128;

    private final List<BlockPosition> stuck = new ArrayList<>();
    private final PacketWorld world;
    private final MovingPistons pistons;
    private final ShulkerLids shulkerLids;
    private final ShapeUpdates shapeUpdates;

    public BlockEvents(PacketWorld world, MovingPistons pistons, ShulkerLids shulkerLids, ShapeUpdates shapeUpdates) {
        this.world = world;
        this.pistons = pistons;
        this.shulkerLids = shulkerLids;
        this.shapeUpdates = shapeUpdates;
    }

    public void blockEvent(BlockEvent packet) {
        BlockType block = packet.blockType();
        if (PISTONS.contains(block)) {
            boolean pulls = block.equals(BlockType.STICKY_PISTON);
            pistonEvent(packet.position(), pulls, packet.eventType() == EXTEND, packet.eventData());
        } else if (BlockKinds.isShulkerBox(block)) {
            BlockPosition at = packet.position();
            shulkerLids.blockEvent(at, packet.eventType(), packet.eventData(), facing(at));
        }
    }

    public void blockUpdated(int x, int y, int z, int stateId) {
        if (shulkerLids.any()
                && !BlockKinds.isShulkerBox(world.blockState(stateId).type())) {
            shulkerLids.blockRemoved(x, y, z);
        }
    }

    public void chunkUpdated(int chunkX, int chunkZ) {
        shulkerLids.chunkRemoved(chunkX, chunkZ);
    }

    // PistonBaseBlock.triggerEvent
    private void pistonEvent(BlockPosition base, boolean pulls, boolean extending, int eventData) {
        boolean piston =
                blocks(base, base).containsAny(BlockKind.PISTON).result().canBeTrue()
                        || world.pendingMayBe(BlockKind.PISTON, base.x(), base.y(), base.z());
        if (!piston) {
            return;
        }
        Direction facing = pistonFacing(base, eventData);
        if (!extending && !pulls) {
            move(new PistonMove(cells(base, base.relative(facing, 1)), facing, false, false));
            return;
        }
        BlockPosition end = base.relative(facing, PUSH_REACH);
        boolean onlyInFront =
                blocks(base, end).containsAny(BlockKind.STICKY).result().isFalse() && !stickyPending(base, facing);
        Box moved = onlyInFront
                ? cells(base, base.relative(facing, reach(base, facing, extending)))
                : stuckTogether(base, facing, extending);
        move(new PistonMove(moved, facing, extending, !onlyInFront));
    }

    // PistonStructureResolver, a block takes along what lies ahead of it and a sticky one all it touches
    private Box stuckTogether(BlockPosition base, Direction facing, boolean extending) {
        Direction pushed = extending ? facing : facing.opposite();
        stuck.clear();
        stuck.add(base.relative(facing, extending ? 1 : PULL_REACH));
        Box moved = cells(base, base.relative(facing, PULL_REACH));
        int depth = 1;
        int depthEnd = 1;
        for (int index = 0; index < stuck.size(); index++) {
            if (index == depthEnd) {
                depth++;
                depthEnd = stuck.size();
            }
            if (index == MAX_STUCK) {
                return cells(
                        base.offset(-PUSH_REACH, -PUSH_REACH, -PUSH_REACH),
                        base.offset(PUSH_REACH, PUSH_REACH, PUSH_REACH));
            }
            BlockPosition at = stuck.get(index);
            moved = moved.minmax(cells(at, at)).minmax(cells(at.relative(pushed), at.relative(pushed)));
            if (depth == MAX_PUSHED) {
                continue;
            }
            boolean sticky = mayBeSticky(at);
            for (Direction side : DIRECTIONS) {
                BlockPosition next = at.relative(side);
                if ((sticky || side == pushed) && !next.equals(base) && !certainlyAir(next) && !stuck.contains(next)) {
                    stuck.add(next);
                }
            }
        }
        return moved;
    }

    private boolean certainlyAir(BlockPosition at) {
        BlockState state = serverBlock(at);
        return state != null && state.isAir();
    }

    private boolean mayBeSticky(BlockPosition at) {
        return blocks(at, at).containsAny(BlockKind.STICKY).result().canBeTrue()
                || world.pendingMayBe(BlockKind.STICKY, at.x(), at.y(), at.z());
    }

    private boolean stickyPending(BlockPosition base, Direction facing) {
        for (int ahead = 1; ahead <= PUSH_REACH; ahead++) {
            BlockPosition at = base.relative(facing, ahead);
            if (world.pendingMayBe(BlockKind.STICKY, at.x(), at.y(), at.z())) {
                return true;
            }
        }
        return false;
    }

    private int reach(BlockPosition base, Direction facing, boolean extending) {
        if (!extending) {
            return PULL_REACH;
        }
        for (int ahead = 1; ahead < PUSH_REACH; ahead++) {
            BlockPosition at = base.relative(facing, ahead);
            if (certainlyAir(at)) {
                return ahead;
            }
        }
        return PUSH_REACH;
    }

    // PistonBaseBlock.moveBlocks sets the blocks without UPDATE_CLIENTS
    private void move(PistonMove move) {
        pistons.move(move);
        shapeUpdates.updateShapes(move.blocks());
    }

    // PistonBaseBlock.checkIfExtend sends the facing as the event's data, Direction.from3DDataValue
    private Direction pistonFacing(BlockPosition at, int eventData) {
        Direction facing = facing(at);
        return facing == null ? DIRECTIONS[Math.floorMod(eventData, DIRECTIONS.length)] : facing;
    }

    private @Nullable Direction facing(BlockPosition at) {
        BlockState state = serverBlock(at);
        return state == null ? null : state.get(BlockProperty.FACING);
    }

    // the client reads the event behind every block sent before it
    private @Nullable BlockState serverBlock(BlockPosition at) {
        BlockState pending = world.pendingBlock(at.x(), at.y(), at.z());
        if (pending != null) {
            return pending;
        }
        return world.block(at.x(), at.y(), at.z()) instanceof PossibleBlock.Certain(BlockState state) ? state : null;
    }

    private WorldQuery blocks(BlockPosition from, BlockPosition to) {
        return world.query().box(Box.of(from.x(), from.y(), from.z(), to.x(), to.y(), to.z()));
    }

    private static Box cells(BlockPosition from, BlockPosition to) {
        return Box.of(from.x(), from.y(), from.z(), to.x(), to.y(), to.z()).expandTowards(1.0, 1.0, 1.0);
    }
}
