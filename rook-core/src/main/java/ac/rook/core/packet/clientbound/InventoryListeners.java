/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.clientbound;

import ac.rook.core.player.RookPlayer;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.packet.ClientboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.user.attachment.Attachment;

public final class InventoryListeners implements ProtocolListeners {

    private static final PacketTypes<ClientboundPacket> SCREEN_PACKETS = PacketTypes.of(
            Play.Clientbound.OPEN_BOOK,
            Play.Clientbound.OPEN_SIGN_EDITOR,
            Play.Clientbound.SHOW_DIALOG,
            Play.Clientbound.CLEAR_DIALOG,
            Play.Clientbound.RESOURCE_PACK_PUSH);

    private final Attachment<RookPlayer> players;

    public InventoryListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.after(players, Play.Clientbound.OPEN_SCREEN, (packet, player, context) -> {
            player.trackers().clientLoad().screenReplaced(context);
            if (!player.trackers().mods().lookup().isOwn(context)) {
                player.trackers().inventory().openScreen(packet, context);
            }
        });
        listeners.after(
                players,
                Play.Clientbound.OPEN_SIGN_EDITOR,
                (packet, player, context) -> player.signEditors().open(packet, context));
        listeners.after(
                players,
                Play.Clientbound.MERCHANT_OFFERS,
                (packet, player, context) -> player.trackers().inventory().merchantOffers(packet, context));
        listeners.after(
                players,
                Play.Clientbound.MOUNT_SCREEN_OPEN,
                (packet, player, context) -> player.trackers().inventory().mountScreenOpen(packet, context));
        listeners.after(players, Play.Clientbound.CONTAINER_CLOSE, (packet, player, context) -> {
            player.trackers().clientLoad().screenReplaced(context);
            if (!player.trackers().mods().lookup().closes(packet, context)) {
                player.trackers().inventory().containerClose(packet, context);
            }
        });
        listeners.after(players, Play.Clientbound.PLAYER_COMBAT_KILL, (packet, player, context) -> {
            player.trackers().inventory().playerCombatKill(packet, context);
            player.trackers().health().playerCombatKill(packet, context);
        });
        listeners.after(
                players,
                SCREEN_PACKETS,
                (_, player, context) -> player.trackers().inventory().screenReplaced(context));
        listeners.after(
                players,
                Play.Clientbound.GAME_EVENT,
                (packet, player, context) -> player.trackers().inventory().gameEvent(packet, context));
        listeners.after(players, Play.Clientbound.CONTAINER_SET_SLOT, (packet, player, context) -> {
            if (!player.trackers().mods().lookup().isOwn(context)) {
                player.trackers().inventory().containerSetSlot(packet, context);
            }
        });
        listeners.after(
                players,
                Play.Clientbound.CONTAINER_SET_CONTENT,
                (packet, player, context) -> player.trackers().inventory().containerSetContent(packet, context));
        listeners.after(
                players,
                Play.Clientbound.SET_CURSOR_ITEM,
                (packet, player, context) -> player.trackers().inventory().setCursorItem(packet, context));
        listeners.after(
                players,
                Play.Clientbound.SET_PLAYER_INVENTORY,
                (packet, player, context) -> player.trackers().inventory().setPlayerInventory(packet, context));
        listeners.after(
                players,
                Play.Clientbound.SET_HELD_SLOT,
                (packet, player, context) -> player.trackers().inventory().setSelectedSlot(packet, context));
        listeners.after(
                players,
                Play.Clientbound.COOLDOWN,
                (packet, player, context) -> player.inventory().cooldowns().cooldown(packet, context));
    }
}
