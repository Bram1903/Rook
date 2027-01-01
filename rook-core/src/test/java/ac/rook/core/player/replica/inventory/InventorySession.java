/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.replica.inventory;

import ac.rook.core.PlaySession;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.world.WorldSession;
import ac.rook.protocol.packet.Packet;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.type.PacketType;
import ac.rook.protocol.release.Release;
import ac.rook.protocol.world.inventory.ContainerInput;
import ac.rook.protocol.world.item.HashedStack;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

// a player whose server writes its slots, each write in a tick of its own between its two pings, which the caller
// receives or leaves pending, and whose client clicks and uses
final class InventorySession {

    static final int HOTBAR = 36;
    static final int CHEST = 6;
    static final int OFF_HAND = 45;

    private final WorldSession world;
    private final Release release;

    InventorySession(Release release) {
        this.release = release;
        this.world = new WorldSession(release);
        receive(serverTick(() -> {}));
    }

    RookPlayer player() {
        return world.player();
    }

    Inventory inventory() {
        return player().inventory();
    }

    PlaySession session() {
        return world.session();
    }

    ItemStack stack(ItemType type, int count) {
        return player().user().data().itemStack(type, count);
    }

    // a stack as the client of this release describes it in a click
    HashedStack described(ItemStack stack) {
        if (stack.isEmpty()) {
            return HashedStack.EMPTY;
        }
        return release.isAtLeast(Release.V1_21_5) ? HashedStack.of(stack.type(), stack.count()) : HashedStack.of(stack);
    }

    int[] serverTick(Runnable sent) {
        return world.serverTick(sent);
    }

    void receive(int[] pings) {
        world.receive(pings);
    }

    int[] setSlot(int containerId, int slot, ItemStack item) {
        return serverTick(() -> world.setSlot(containerId, slot, item));
    }

    int[] openChest(int containerId) {
        return serverTick(() -> world.openChest(containerId));
    }

    // a click that left these slots and this carried item, as the client applied it
    void click(int containerId, int slot, Map<Integer, ItemStack> changed, ItemStack carried) {
        click(containerId, slot, ContainerInput.PICKUP, 0, changed, carried);
    }

    void click(
            int containerId,
            int slot,
            ContainerInput input,
            int button,
            Map<Integer, ItemStack> changed,
            ItemStack carried) {
        Map<Integer, HashedStack> described = new HashMap<>();
        changed.forEach((number, stack) -> described.put(number, described(stack)));
        session().send(Play.Serverbound.CONTAINER_CLICK, (ContainerClick packet) -> {
            packet.containerId(containerId);
            packet.slot(slot);
            packet.button(button);
            packet.containerInput(input);
            packet.changedSlots(described);
            packet.carriedItem(described(carried));
        });
    }

    <P extends Packet> void send(PacketType<P> type, Consumer<P> fields) {
        session().send(type, fields);
    }
}
