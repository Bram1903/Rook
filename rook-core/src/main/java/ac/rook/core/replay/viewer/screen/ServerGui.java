/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.replay.viewer.screen;

import ac.rook.core.player.replica.inventory.slot.InventoryIndex;
import ac.rook.core.replay.viewer.client.ViewerClient;
import ac.rook.core.replay.viewer.control.Hotbar;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetContent;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetSlot;
import ac.rook.protocol.packet.play.clientbound.inventory.SetCursorItem;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.ClientboundContainerClose;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.OpenScreen;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.play.serverbound.inventory.ServerboundContainerClose;
import ac.rook.protocol.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

// a GUI the server opens for the viewer, with the hotbar of the replay below it in place of their own inventory
public final class ServerGui {

    private static final int NONE = -1;

    private final ViewerClient client;
    private final Hotbar hotbar;
    private int id = NONE;
    private int size;

    public ServerGui(ViewerClient client, Hotbar hotbar) {
        this.client = client;
        this.hotbar = hotbar;
    }

    // whether it is of the GUI, so the client gets it
    public boolean toClient(ClientboundPacket packet) {
        return switch (packet) {
            case OpenScreen open -> {
                id = open.containerId();
                size = 0;
                yield true;
            }
            case ContainerSetContent content
            when content.containerId() == id -> {
                content(content);
                yield true;
            }
            case ContainerSetSlot slot when slot.containerId() == id -> slot.slot() < size;
            case SetCursorItem _ -> id != NONE;
            case ClientboundContainerClose close
            when close.containerId() == id -> {
                closed();
                yield true;
            }
            default -> false;
        };
    }

    // whether it is of the GUI, so the server gets it
    public boolean toServer(ServerboundPacket packet) {
        return switch (packet) {
            case ContainerClick click -> click.containerId() == id;
            case ServerboundContainerClose close
            when close.containerId() == id -> {
                closed();
                yield true;
            }
            default -> false;
        };
    }

    // a client that enters another level drops its screen and sends no packet for it
    public void dropped() {
        if (id != NONE) {
            ServerboundContainerClose close = client.packet(Play.Serverbound.CONTAINER_CLOSE);
            close.containerId(id);
            id = NONE;
            client.receive(close);
        }
    }

    private void content(ContainerSetContent packet) {
        List<ItemStack> items = new ArrayList<>(packet.items());
        size = Math.max(0, items.size() - InventoryIndex.ITEMS_SIZE);
        List<ItemStack> below = hotbar.inventory();
        for (int slot = 0; size + slot < items.size(); slot++) {
            items.set(size + slot, below.get(slot));
        }
        packet.items(items);
    }

    private void closed() {
        id = NONE;
        client.send(hotbar.items());
    }
}
