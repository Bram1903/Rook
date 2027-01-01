/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory;

import ac.rook.core.state.SplitState;
import ac.rook.core.world.SentContext;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetSlot;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.SetCarriedItem;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

// the bytes the tracker allocates for a selected slot the client sends, a slot the server writes and a click, with the
// packets decoded already: nothing for the first, what SplitState costs for the second
class InventoryAllocationTest {

    private static final int PACKETS = 20_000;

    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    @Test
    void aSelectedSlotAllocatesNothing() {
        InventorySession session = new InventorySession(Release.V26_4);
        SetCarriedItem first = session.session().packet(Play.Serverbound.SET_CARRIED_ITEM, packet -> packet.slot(1));
        SetCarriedItem second = session.session().packet(Play.Serverbound.SET_CARRIED_ITEM, packet -> packet.slot(2));
        long[] bytes = new long[1];
        session.session().onPlayerThread(player -> {
            InventoryTracker tracker = player.trackers().inventory();
            for (int packet = 0; packet < PACKETS * 2; packet++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                tracker.setCarriedItem(packet % 2 == 0 ? first : second);
                long after = threads.getCurrentThreadAllocatedBytes();
                if (packet >= PACKETS) {
                    bytes[0] += after - before;
                }
            }
        });
        System.out.println("A selected slot: " + (double) bytes[0] / PACKETS + " bytes");

        assertThat(bytes[0]).isZero();
    }

    // the median of each, since the arrays behind a SplitState and the queue of tasks grow now and then under either
    @Test
    void aSlotWriteCostsWhatSplitStateCosts() {
        InventorySession session = new InventorySession(Release.V26_4);
        ItemStack trident = session.stack(ItemType.TRIDENT, 1);
        ContainerSetSlot write = session.session().packet(Play.Clientbound.CONTAINER_SET_SLOT, packet -> {
            packet.slot(InventorySession.HOTBAR);
            packet.item(trident);
        });
        long[] slot = new long[PACKETS];
        long[] alone = new long[PACKETS];
        session.session().onPlayerThread(player -> {
            SplitState<ItemStack> state = player.transactions().splitState(ItemStack.EMPTY);
            for (int packet = 0; packet < PACKETS * 2; packet++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                player.trackers().inventory().containerSetSlot(write, SentContext.SENT);
                long between = threads.getCurrentThreadAllocatedBytes();
                state.set(trident);
                long after = threads.getCurrentThreadAllocatedBytes();
                if (packet >= PACKETS) {
                    slot[packet - PACKETS] = between - before;
                    alone[packet - PACKETS] = after - between;
                }
            }
        });
        Arrays.sort(slot);
        Arrays.sort(alone);
        System.out.println("A slot write: " + slot[PACKETS / 2] + " bytes, SplitState.set " + alone[PACKETS / 2]
                + " bytes, the medians");

        assertThat(slot[PACKETS / 2]).isLessThanOrEqualTo(alone[PACKETS / 2]);
    }

    @Test
    void aClickOfOneSlotAllocatesLittle() {
        InventorySession session = new InventorySession(Release.V26_4);
        ItemStack stone = session.stack(ItemType.STONE, 1);
        session.receive(session.setSlot(0, InventorySession.HOTBAR, stone));
        ContainerClick place = click(session, Map.of(InventorySession.HOTBAR, HashedStack.of(ItemType.STONE, 1)));
        ContainerClick pick = click(session, Map.of(InventorySession.HOTBAR, HashedStack.EMPTY));
        long[] bytes = new long[1];
        session.session().onPlayerThread(player -> {
            InventoryTracker tracker = player.trackers().inventory();
            for (int packet = 0; packet < PACKETS * 2; packet++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                tracker.containerClick(packet % 2 == 0 ? pick : place);
                long after = threads.getCurrentThreadAllocatedBytes();
                if (packet >= PACKETS) {
                    bytes[0] += after - before;
                }
            }
        });
        System.out.println("A click of one slot: " + (double) bytes[0] / PACKETS + " bytes");

        // what it allocates with -XX:-DoEscapeAnalysis, since how much the compiler removes differs between runs
        assertThat(bytes[0] / PACKETS).isLessThanOrEqualTo(1064);
    }

    private static ContainerClick click(InventorySession session, Map<Integer, HashedStack> changed) {
        return session.session().packet(Play.Serverbound.CONTAINER_CLICK, packet -> {
            packet.containerId(0);
            packet.slot(InventorySession.HOTBAR);
            packet.containerInput(ContainerInput.PICKUP);
            packet.changedSlots(changed);
            packet.carriedItem(
                    changed.get(InventorySession.HOTBAR).isEmpty()
                            ? HashedStack.of(ItemType.STONE, 1)
                            : HashedStack.EMPTY);
        });
    }
}
