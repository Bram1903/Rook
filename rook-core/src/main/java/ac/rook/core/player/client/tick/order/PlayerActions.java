/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.tick.order;

import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;

public final class PlayerActions {

    private PlayerActions() {}

    // MultiPlayerGameMode.startDestroyBlock and continueDestroyBlock, which predict and send a sequence
    public static boolean breaks(PlayerAction.Action action) {
        return PlayerAction.Action.START_DESTROY_BLOCK.equals(action)
                || PlayerAction.Action.STOP_DESTROY_BLOCK.equals(action);
    }

    public static boolean digs(PlayerAction.Action action) {
        return breaks(action)
                || PlayerAction.Action.ABORT_DESTROY_BLOCK.equals(action)
                || PlayerAction.Action.CHANGE_DESTROY_DIRECTION.equals(action);
    }

    public static boolean drops(PlayerAction.Action action) {
        return PlayerAction.Action.DROP_ITEM.equals(action) || PlayerAction.Action.DROP_ALL_ITEMS.equals(action);
    }

    public static String position(PlayerAction action) {
        return action.x() + " " + action.y() + " " + action.z();
    }
}
