/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.world.change.prediction.use;

import ac.rook.core.player.RookPlayer;
import ac.rook.core.world.PacketWorld;
import ac.rook.core.world.block.BlockKinds;
import ac.rook.core.world.change.PendingBlocks;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.geometry.direction.Direction;
import ac.rook.protocol.geometry.position.BlockPosition;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.world.block.BlockUpdate;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.block.BlockState;
import ac.rook.protocol.world.block.property.BlockProperty;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

// BucketItem.use, for which a server that denies it sends no block. ClientLevel.setBlock keeps the server's block only
// after the blocks beside it took their shape. One of them may change it a second time, and the client then keeps its
// own
final class BucketResync {

    private static final int MAX_A_TICK = 16;
    private static final Direction[] SIDES = Direction.values();

    private final RookPlayer player;
    private final PacketWorld world;
    private final BlockUpdate update;
    private final LongOpenHashSet resent = new LongOpenHashSet();
    private long tick;

    BucketResync(RookPlayer player, PacketWorld world, RookProtocol rookProtocol) {
        this.player = player;
        this.world = world;
        this.update = rookProtocol.packet(Play.Clientbound.BLOCK_UPDATE);
    }

    void pickUp(int x, int y, int z) {
        long now = player.ticks().count();
        if (now != tick) {
            tick = now;
            resent.clear();
        }
        BlockState sent = world.newestServerBlock(x, y, z);
        if (sent != null
                && mayUpdateItself(sent)
                && resent.size() < MAX_A_TICK
                && resent.add(PendingBlocks.position(x, y, z))) {
            update.position(new BlockPosition(x, y, z));
            update.blockState(sent);
            player.user().send(update, Position.CLIENT);
        }
    }

    // a clump may lose a side, or break, as its water goes
    private static boolean mayUpdateItself(BlockState state) {
        boolean waterloggable = state.get(BlockProperty.WATERLOGGED) != null;
        return BlockKinds.connects(state) || waterloggable && BlockKinds.updatesShape(state);
    }

    void pour(int x, int y, int z) {
        pickUp(x, y, z);
        for (Direction side : SIDES) {
            pickUp(x + side.stepX(), y + side.stepY(), z + side.stepZ());
        }
    }
}
