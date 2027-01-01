/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory.slot;

import ac.rook.core.player.connection.transaction.Transactions;

import java.util.Arrays;

// AbstractContainerMenu.stateId counts the packets that wrote a menu, and a click names the newest the client had
public final class MenuStateId {

    private static final int FIRST = 0; // of a new menu, and after 32767

    private final Transactions transactions;
    private long[] writes = new long[0];
    private int newest = FIRST;
    private long countedSince;

    public MenuStateId(Transactions transactions) {
        this.transactions = transactions;
    }

    // AbstractContainerMenu.incrementStateId counts each packet, where a plugin sends any id
    public void sent(int stateId) {
        if (stateId == FIRST || stateId != newest + 1) {
            countedSince = transactions.lastTransactionSent() + 1;
        }
        newest = stateId;
    }

    public void written(int number, Slot slot) {
        if (number >= writes.length) {
            writes = Arrays.copyOf(writes, number + 1);
        }
        writes[number] = slot.newestWrite();
    }

    // an id names one packet as long as they count up. ServerGamePacketListenerImpl.handleContainerClick sends every
    // slot again for a click with an older one
    public void clicked(ContainerSlots menu, int stateId) {
        if (stateId != newest || transactions.lastTransactionReceived() < countedSince) {
            return;
        }
        for (int number = 0; number < writes.length; number++) {
            Slot slot = menu.slot(number);
            if (slot != null) {
                slot.confirmByClient(writes[number]);
            }
        }
    }
}
