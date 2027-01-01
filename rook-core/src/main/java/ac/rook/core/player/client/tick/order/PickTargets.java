/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.order;

import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.entity.Attack;
import ac.rook.protocol.packet.play.serverbound.action.entity.Interact;

public final class PickTargets {

    public static final int NO_ENTITY = Integer.MIN_VALUE;
    public static final long NO_BLOCK = Long.MIN_VALUE;

    private static final int X_OFFSET = 38; // BlockPos.X_OFFSET
    private static final int Z_OFFSET = 12; // BlockPos.Z_OFFSET
    private static final long X_MASK = (1L << 26) - 1; // BlockPos.PACKED_X_MASK
    private static final long Y_MASK = (1L << 12) - 1; // BlockPos.PACKED_Y_MASK
    private static final long Z_MASK = (1L << 26) - 1; // BlockPos.PACKED_Z_MASK

    private PickTargets() {}

    public static int entityId(ServerboundPacket packet) {
        return switch (packet) {
            case Attack attack -> attack.entityId();
            case Interact interact -> interact.entityId();
            default -> NO_ENTITY;
        };
    }

    public static long block(ServerboundPacket packet) {
        return switch (packet) {
            case UseItemOn use -> packed(use.x(), use.y(), use.z());
            case PlayerAction action
            when targetsDugBlock(action.action()) -> packed(action.x(), action.y(), action.z());
            default -> NO_BLOCK;
        };
    }

    public static long packed(int x, int y, int z) {
        return (x & X_MASK) << X_OFFSET | (y & Y_MASK) | (z & Z_MASK) << Z_OFFSET;
    }

    private static boolean targetsDugBlock(PlayerAction.Action action) {
        return PlayerActions.breaks(action) || PlayerAction.Action.CHANGE_DESTROY_DIRECTION.equals(action);
    }
}
