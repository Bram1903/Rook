/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.moving;

import ac.rook.core.math.Span;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import org.jspecify.annotations.Nullable;

public final class ShulkerLids {

    private static final int LID_EVENT = 1; // ShulkerBoxBlockEntity.triggerEvent, b0, b1 is its openCount
    private static final int OPEN_LID = 1; // ShulkerBoxBlockEntity.triggerEvent
    private static final int ANIMATION_TICKS = 10; // ShulkerBoxBlockEntity.updateAnimation, 0.1 a tick
    private static final int PUSH_DELAY = 1; // Minecraft.tick, the block entities after the player
    private static final double LID_REACH = 1.01; // ShulkerBoxBlockEntity.moveCollidedEntities, progress 1.0 + 0.01
    private static final double LID_PEEK = 0.5; // ShulkerBoxBlockEntity.getBoundingBox, half its progress
    private static final double PUSH_PER_TICK = 0.1F + 0.01; // ShulkerBoxBlockEntity.moveCollidedEntities

    private final Transactions transactions;
    private final ClientTicks ticks;
    private final ObjectArrayList<Lid> lids = new ObjectArrayList<>();

    public ShulkerLids(Transactions transactions, ClientTicks ticks) {
        this.transactions = transactions;
        this.ticks = ticks;
    }

    public void blockEvent(BlockPosition at, int eventType, int openCount, @Nullable Direction facing) {
        if (eventType != LID_EVENT || openCount > OPEN_LID) {
            return;
        }
        Lid lid = lid(Box.of(at.x(), at.y(), at.z(), at.x() + 1.0, at.y() + 1.0, at.z() + 1.0));
        lid.facing(facing);
        int event = ++lid.events;
        if (openCount == 0) {
            transactions.queueToPostPing(() -> ticks.queueToTickEnd(ANIMATION_TICKS, () -> closed(lid, event)));
            return;
        }
        lid.lastOpening = event;
        transactions.queueToPrePing(() -> lid.opening = true);
        transactions.queueToPostPing(
                () -> ticks.queueToTickEnd(ANIMATION_TICKS + PUSH_DELAY, () -> opened(lid, event)));
    }

    // LevelChunk.setBlockState removes the block entity with its block
    public void blockRemoved(int x, int y, int z) {
        for (int index = 0; index < lids.size(); index++) {
            Lid lid = lids.get(index);
            if (lid.cell.minX() == x && lid.cell.minY() == y && lid.cell.minZ() == z) {
                removed(lid);
            }
        }
    }

    // LevelChunk.replaceWithPacketData and ClientChunkCache.drop leave none of its block entities
    public void chunkRemoved(int chunkX, int chunkZ) {
        for (int index = 0; index < lids.size(); index++) {
            Lid lid = lids.get(index);
            if ((int) lid.cell.minX() >> 4 == chunkX && (int) lid.cell.minZ() >> 4 == chunkZ) {
                removed(lid);
            }
        }
    }

    public boolean any() {
        return !lids.isEmpty();
    }

    public void newLevel() {
        lids.clear();
    }

    private void removed(Lid lid) {
        int event = lid.events;
        transactions.queueToPostPing(() -> closed(lid, event));
    }

    public boolean mayFill(AxisAlignedBox box) {
        for (int index = 0; index < lids.size(); index++) {
            if (lids.get(index).mayFill.intersects(box)) {
                return true;
            }
        }
        return false;
    }

    boolean mayFillBlock(int x, int y, int z) {
        for (int index = 0; index < lids.size(); index++) {
            if (lids.get(index).mayFill.intersects(x, y, z, x + 1.0, y + 1.0, z + 1.0)) {
                return true;
            }
        }
        return false;
    }

    public void pushOn(AxisAlignedBox box, Displacement into) {
        for (int index = 0; index < lids.size(); index++) {
            Lid lid = lids.get(index);
            if (lid.opening && lid.reach.intersects(box)) {
                lid.pushOn(into);
            }
        }
    }

    // ShulkerBoxBlockEntity.tick, once the entities have ticked
    public void pushEntities(LidPush push) {
        for (int index = 0; index < lids.size(); index++) {
            Lid lid = lids.get(index);
            if (lid.opening) {
                push.push(lid.opened(lid.facing, 1.0 + PUSH_PER_TICK), lid.facing);
            }
        }
    }

    private Lid lid(Box cell) {
        for (int index = 0; index < lids.size(); index++) {
            if (lids.get(index).cell.equals(cell)) {
                return lids.get(index);
            }
        }
        Lid lid = new Lid(cell);
        lids.add(lid);
        return lid;
    }

    private void closed(Lid lid, int event) {
        if (lid.events == event) {
            lids.remove(lid);
        }
    }

    private static void opened(Lid lid, int event) {
        if (lid.lastOpening == event) {
            lid.opening = false;
        }
    }

    private static final class Lid {

        private final Box cell;
        private Box reach;
        private Box mayFill;
        private @Nullable Direction facing;
        private int events;
        private int lastOpening;
        private boolean opening;

        private Lid(Box cell) {
            this.cell = cell;
            this.reach = cell;
            this.mayFill = cell;
        }

        private void facing(@Nullable Direction facing) {
            this.facing = facing;
            reach = opened(facing, LID_REACH);
            mayFill = opened(facing, LID_PEEK);
        }

        private Box opened(@Nullable Direction facing, double by) {
            return facing == null
                    ? cell.inflate(by)
                    : cell.expandTowards(facing.stepX() * by, facing.stepY() * by, facing.stepZ() * by);
        }

        private void pushOn(Displacement into) {
            Direction direction = facing;
            if (direction == null) {
                into.x().add(-PUSH_PER_TICK, PUSH_PER_TICK);
                into.y().add(-PUSH_PER_TICK, PUSH_PER_TICK);
                into.z().add(-PUSH_PER_TICK, PUSH_PER_TICK);
                return;
            }
            Span axis = into.along(direction.axis());
            double push = PUSH_PER_TICK * (direction.stepX() + direction.stepY() + direction.stepZ());
            axis.add(Math.min(push, 0.0), Math.max(push, 0.0));
        }
    }
}
