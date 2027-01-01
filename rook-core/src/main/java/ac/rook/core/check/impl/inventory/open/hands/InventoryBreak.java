/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.check.impl.inventory.open.hands;

import ac.rook.core.check.info.CheckCategory;
import ac.rook.core.check.info.CheckInfo;
import ac.rook.core.check.type.PacketCheck;
import ac.rook.core.mitigation.MitigationLadder;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.client.tick.order.PlayerActions;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.type.PacketTypes;
import org.jspecify.annotations.Nullable;

public final class InventoryBreak implements PacketCheck<PlayerAction> {

    public static final CheckInfo INFO = CheckInfo.of(
                    CheckCategory.INVENTORY, "Inventory", "Break", "Broke a block with an inventory open")
            .alertAt(3, 10)
            .banAt(10)
            .withFamily();

    @Override
    public PacketTypes<PlayerAction> packetTypes() {
        return PacketTypes.of(Play.Serverbound.PLAYER_ACTION);
    }

    @Override
    public void packet(RookPlayer player, PlayerAction action) {
        String breaking = breaking(action.action());
        if (breaking != null && (player.inventory().menus().open().isTrue() || startedAfterClose(player, action))) {
            flagAndMitigate(
                    player,
                    MitigationLadder.INVENTORY,
                    MitigationLadder.BREAK,
                    breaking + " at " + PlayerActions.position(action));
        }
    }

    private static @Nullable String breaking(PlayerAction.Action action) {
        if (PlayerAction.Action.START_DESTROY_BLOCK.equals(action)) {
            return "started";
        }
        if (PlayerAction.Action.CHANGE_DESTROY_DIRECTION.equals(action)) {
            return "rotated";
        }
        return PlayerAction.Action.STOP_DESTROY_BLOCK.equals(action) ? "finished" : null;
    }

    private static boolean startedAfterClose(RookPlayer player, PlayerAction action) {
        return PlayerAction.Action.START_DESTROY_BLOCK.equals(action.action())
                && player.inventory().menus().open().isFalse();
    }
}
