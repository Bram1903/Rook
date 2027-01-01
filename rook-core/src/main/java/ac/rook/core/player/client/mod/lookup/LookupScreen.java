/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.player.client.mod.lookup;

import ac.rook.core.config.mod.ModKey;
import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.RookProtocol;
import ac.rook.protocol.chat.Text;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.clientbound.BundleDelimiter;
import ac.rook.protocol.packet.play.clientbound.inventory.ContainerSetSlot;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.ClientboundContainerClose;
import ac.rook.protocol.packet.play.clientbound.inventory.screen.OpenScreen;
import ac.rook.protocol.user.pipeline.Position;
import ac.rook.protocol.world.inventory.MenuType;
import ac.rook.protocol.world.item.ItemStack;
import ac.rook.protocol.world.item.ItemType;
import ac.rook.protocol.world.item.component.DataComponentType;

import java.util.List;

// an anvil with one item for each key, whose name AnvilScreen.slotChanged sends back as the client reads it. One
// bundle, so the client opens and closes it in one task and never draws it
final class LookupScreen {

    static final int CONTAINER_ID = 101; // one past ServerPlayer.nextContainerCounter

    private final RookProtocol rookProtocol;

    LookupScreen(RookProtocol rookProtocol) {
        this.rookProtocol = rookProtocol;
    }

    void send(RookPlayer player, List<ModKey> keys) {
        BundleDelimiter delimiter = rookProtocol.packet(Play.Clientbound.BUNDLE_DELIMITER);
        send(player, delimiter);
        OpenScreen open = rookProtocol.packet(Play.Clientbound.OPEN_SCREEN);
        open.containerId(CONTAINER_ID);
        open.menuType(MenuType.ANVIL);
        open.title(Text.literal(""));
        send(player, open);
        ItemStack book = player.user().data().itemStack(ItemType.BOOK, 1);
        ContainerSetSlot slot = rookProtocol.packet(Play.Clientbound.CONTAINER_SET_SLOT);
        slot.containerId(CONTAINER_ID);
        for (int index = 0; index < keys.size(); index++) {
            slot.item(book.with(DataComponentType.CUSTOM_NAME, LookupName.of(index, keys.get(index))));
            send(player, slot);
        }
        ClientboundContainerClose close = rookProtocol.packet(Play.Clientbound.CONTAINER_CLOSE);
        close.containerId(CONTAINER_ID);
        send(player, close);
        send(player, delimiter);
        player.user().flush();
    }

    private static void send(RookPlayer player, ClientboundPacket packet) {
        player.user().send(packet, Position.CLIENT);
    }
}
