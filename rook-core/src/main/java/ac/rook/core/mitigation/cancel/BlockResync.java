/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.mitigation.cancel;

import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.packet.play.serverbound.action.block.PlayerAction;
import ac.rook.protocol.packet.play.serverbound.action.block.UseItemOn;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;

import java.util.Arrays;

// Sends no block. Once a click is acknowledged, BlockStatePredictionHandler.endPredictionsUpTo puts back every block it
// changed on the client. Reading one from the server is dangerous too: a dropped click may be anywhere in the world,
// and its chunk would be loaded for it on the main thread
public final class BlockResync {

    private final RookPlayer player;
    private final InventoryResync inventoryResync;
    private long[] serials = new long[4];
    private int[] sequences = new int[4];
    private boolean[] usesItem = new boolean[4];
    private int count;
    private boolean placedBeforeAccept;

    BlockResync(RookPlayer player, InventoryResync inventoryResync) {
        this.player = player;
        this.inventoryResync = inventoryResync;
    }

    // ServerGamePacketListenerImpl.handleUseItemOn places nothing while it waits for an accept, and sends no slot back
    public void useItemOn(UseItemOn packet, long serial) {
        placedBeforeAccept |= player.teleports().pending();
        add(serial, packet.sequence(), true);
    }

    private void add(long serial, int sequence, boolean mayUseItem) {
        if (count == serials.length) {
            serials = Arrays.copyOf(serials, count * 2);
            sequences = Arrays.copyOf(sequences, count * 2);
            usesItem = Arrays.copyOf(usesItem, count * 2);
        }
        serials[count] = serial;
        sequences[count] = sequence;
        usesItem[count] = mayUseItem;
        count++;
    }

    public void destroyBlock(PlayerAction packet, long serial) {
        add(serial, packet.sequence(), false);
    }

    // the client already took the item it used from its stack
    public void itemNotUsed(UseItem packet) {
        player.trackers().world().acks().ackUpTo(packet.sequence());
        inventoryResync.request();
    }

    public void cancelled(long serial, CancelReason reason) {
        for (int index = count - 1; index >= 0; index--) {
            if (serials[index] == serial) {
                resync(index, reason);
                return;
            }
        }
    }

    // the client has what it changed until the ack
    private void resync(int index, CancelReason reason) {
        player.trackers().world().acks().ackUpTo(sequences[index]);
        if (reason.byCheck()) {
            player.trackers().world().mitigated(sequences[index]);
        } else if (reason.equals(CancelReason.of(Limit.GHOST_PLACEMENT))) {
            player.trackers().world().denied(sequences[index]);
        }
        if (usesItem[index]) {
            inventoryResync.request();
        }
    }

    public void tickEnd() {
        if (placedBeforeAccept && !player.teleports().pending()) {
            placedBeforeAccept = false;
            inventoryResync.request();
        }
        count = 0;
    }
}
