/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.moving;

import ac.rook.core.math.BlockRange;
import ac.rook.core.player.client.tick.ClientTicks;
import ac.rook.core.player.client.tick.rate.TickRate;
import ac.rook.core.player.connection.transaction.Transactions;
import ac.rook.core.world.block.BlockKind;
import ac.rook.protocol.geometry.shape.AxisAlignedBox;
import ac.rook.protocol.geometry.shape.Box;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.ArrayList;
import java.util.List;

// PistonBaseBlock.moveBlocks on the client. The server sends the blocks only once they land
public final class MovingPistons {

    private static final int LANDING_TICKS = 3; // PistonMovingBlockEntity.tick, 0.5 a tick and one more to land
    // PistonBaseBlock.isPushable, moveBlocks: no block entity is pushed, and no fluid stays
    private static final int PUSHED_KINDS = ~(BlockKind.GEYSER.bit() | BlockKind.FLUID.bit());
    private static final int PUSHED_WITHOUT_SLIME = PUSHED_KINDS & ~BlockKind.STICKY.bit();

    private final Transactions transactions;
    private final ClientTicks ticks;
    private final TickRate rate;
    private final ObjectArrayList<MovingPiston> moving = new ObjectArrayList<>();
    private final List<PistonListener> listeners = new ArrayList<>();
    private long tickEnds;

    public MovingPistons(Transactions transactions, ClientTicks ticks) {
        this.transactions = transactions;
        this.ticks = ticks;
        this.rate = ticks.rate();
    }

    public void listen(PistonListener listener) {
        listeners.add(listener);
    }

    public void move(PistonMove move) {
        MovingPiston piston = moving(move);
        piston.landingTick = tickEnds + 1 + LANDING_TICKS;
        piston.landed = false;
        piston.ticked = false;
        int event = ++piston.events;
        if (piston.ping <= transactions.lastTransactionReceived()) {
            piston.ping = transactions.lastTransactionSent() + 1;
        }
        transactions.queueToPrePing(() -> piston.mayBeHandled = true);
        transactions.queueToPostPing(() -> ticks.queueToTickEnd(LANDING_TICKS, () -> ticked(piston, event)));
        for (int index = 0; index < listeners.size(); index++) {
            listeners.get(index).pistonMoved(move.blocks());
        }
    }

    public void serverTickEnd() {
        if (rate.serverFrozen()) {
            return;
        }
        long tick = ++tickEnds;
        for (int index = 0; index < moving.size(); index++) {
            MovingPiston piston = moving.get(index);
            if (piston.landingTick == tick) {
                transactions.queueToPrePing(() -> landed(piston, tick));
            }
        }
    }

    private MovingPiston moving(PistonMove move) {
        for (int index = 0; index < moving.size(); index++) {
            if (moving.get(index).move.equals(move)) {
                return moving.get(index);
            }
        }
        MovingPiston piston = new MovingPiston(move);
        moving.add(piston);
        return piston;
    }

    private void landed(MovingPiston piston, long landingTick) {
        if (piston.landingTick == landingTick) {
            piston.landed = true;
            removeLanded(piston);
        }
    }

    // PistonMovingBlockEntity.tick, whose last push on the client may come after the one on the server has landed
    private void ticked(MovingPiston piston, int event) {
        if (piston.events == event) {
            piston.ticked = true;
            removeLanded(piston);
        }
    }

    private void removeLanded(MovingPiston piston) {
        if (piston.landed && piston.ticked) {
            moving.remove(piston);
        }
    }

    public void newLevel() {
        moving.clear();
    }

    public boolean any() {
        return !moving.isEmpty();
    }

    public boolean covers(int x, int y, int z) {
        for (int index = 0; index < moving.size(); index++) {
            if (moving.get(index).updated.contains(x, y, z)) {
                read(moving.get(index));
                return true;
            }
        }
        return false;
    }

    private void read(MovingPiston piston) {
        if (piston.ping > transactions.lastTransactionReceived()) {
            transactions.reads().add(piston.ping);
        }
    }

    public int pushedKinds(int x, int y, int z) {
        int kinds = 0;
        for (int index = 0; index < moving.size(); index++) {
            MovingPiston piston = moving.get(index);
            if (piston.move.blocks().contains(x + 0.5, y + 0.5, z + 0.5)) {
                kinds |= piston.move.mayMoveSlime() ? PUSHED_KINDS : PUSHED_WITHOUT_SLIME;
            }
        }
        return kinds;
    }

    public boolean intersects(BlockRange blocks) {
        for (int index = 0; index < moving.size(); index++) {
            if (moving.get(index)
                    .updated
                    .intersects(
                            blocks.minX(),
                            blocks.minY(),
                            blocks.minZ(),
                            blocks.maxX() + 1.0,
                            blocks.maxY() + 1.0,
                            blocks.maxZ() + 1.0)) {
                return true;
            }
        }
        return false;
    }

    public boolean mayReach(double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        for (int index = 0; index < moving.size(); index++) {
            if (moving.get(index).move.blocks().intersects(minX, minY, minZ, maxX, maxY, maxZ)) {
                return true;
            }
        }
        return false;
    }

    public void pushOn(AxisAlignedBox box, Displacement into) {
        if (!rate.blockEntitiesMayTick()) {
            return;
        }
        for (int index = 0; index < moving.size(); index++) {
            MovingPiston piston = moving.get(index);
            if (piston.mayPush(box)) {
                piston.move.pushOn(into);
            }
        }
    }

    public boolean slimeMayPush(AxisAlignedBox box) {
        for (int index = 0; index < moving.size(); index++) {
            MovingPiston piston = moving.get(index);
            if (piston.move.mayMoveSlime() && piston.mayPush(box)) {
                return true;
            }
        }
        return false;
    }

    private static final class MovingPiston {

        private final PistonMove move;
        private final Box updated;
        private long landingTick;
        private long ping;
        private boolean mayBeHandled;
        private boolean landed;
        private boolean ticked;
        private int events;

        private MovingPiston(PistonMove move) {
            this.move = move;
            this.updated = move.blocks().inflate(1.0);
        }

        private boolean mayPush(AxisAlignedBox box) {
            return mayBeHandled && updated.intersects(box);
        }
    }
}
