/*
 * Copyright (c) 2026 Bram
 *
 * Licensed under the PolyForm Internal Use License 1.0.0 with the additional permissions in
 * LICENSE-ADDITIONAL.md. See LICENSE in the root of the Rook repository.
 */
package ac.rook.core.packet.serverbound;

import ac.rook.core.mitigation.MitigationType;
import ac.rook.core.mitigation.limit.Limit;
import ac.rook.core.mitigation.recorded.cancel.CancelReason;
import ac.rook.core.player.RookPlayer;
import ac.rook.core.player.action.click.UseStep;
import ac.rook.core.player.replica.inventory.click.ClosedInventoryClick;
import ac.rook.core.player.replica.inventory.use.UsableItems;
import ac.rook.protocol.event.ListenerRegistry;
import ac.rook.protocol.event.ProtocolListeners;
import ac.rook.protocol.event.packet.context.ListenContext;
import ac.rook.protocol.packet.ServerboundPacket;
import ac.rook.protocol.packet.play.Play;
import ac.rook.protocol.packet.play.serverbound.action.item.UseItem;
import ac.rook.protocol.packet.play.serverbound.inventory.ContainerClick;
import ac.rook.protocol.packet.type.PacketTypes;
import ac.rook.protocol.user.attachment.Attachment;
import org.jspecify.annotations.Nullable;

public final class InventoryListeners implements ProtocolListeners {

    private static final PacketTypes<ServerboundPacket> SCREEN_PACKETS = PacketTypes.of(
            Play.Serverbound.PLACE_RECIPE,
            Play.Serverbound.SET_BEACON,
            Play.Serverbound.CONTAINER_SLOT_STATE_CHANGED,
            Play.Serverbound.BUNDLE_ITEM_SELECTED,
            Play.Serverbound.EDIT_BOOK,
            Play.Serverbound.SET_COMMAND_BLOCK,
            Play.Serverbound.SET_COMMAND_MINECART,
            Play.Serverbound.SET_STRUCTURE_BLOCK,
            Play.Serverbound.SET_JIGSAW_BLOCK,
            Play.Serverbound.JIGSAW_GENERATE,
            Play.Serverbound.SET_TEST_BLOCK,
            Play.Serverbound.TEST_INSTANCE_BLOCK_ACTION,
            Play.Serverbound.CHANGE_GAME_MODE,
            Play.Serverbound.CHANGE_DIFFICULTY,
            Play.Serverbound.LOCK_DIFFICULTY,
            Play.Serverbound.SET_GAME_RULE);

    private final Attachment<RookPlayer> players;

    public InventoryListeners(Attachment<RookPlayer> players) {
        this.players = players;
    }

    @Override
    public void register(ListenerRegistry listeners) {
        listeners.listen(players, Play.Serverbound.USE_ITEM, (packet, player, context) -> {
            player.trackers().inventory().ensureSlotSent();
            player.itemUses().useItem(player.inventory().itemInHand(packet.hand()));
            player.trackers().dig().use(packet.hand());
            player.trackers().food().useItem(packet);
            player.trackers().stew().useItem(packet);
            player.trackers().inventory().useItem(packet);
            player.trackers().world().useItem(packet);
            player.trackers()
                    .inventory()
                    .useBucket(packet, player.trackers().world().uses().mayLeave());
            player.trackers().crystal().predicted(packet.sequence());
            player.trackers().spinAttack().useItem();
            player.trackers().rotation().useItem(packet);
            player.packetCancels().startHold(context.serial());
            player.checks().packet(packet, context.nanos());
            CancelReason reason = cancelReason(player, packet, context.nanos());
            if (reason != null) {
                player.packetCancels().cancel(MitigationType.ITEM_USE, packet, reason, context);
                player.packetCancels().blockResync().itemNotUsed(packet);
            }
        });
        listeners.listen(players, Play.Serverbound.SET_CARRIED_ITEM, (packet, player, context) -> {
            player.trackers().inventory().setCarriedItem(packet);
            player.trackers().attackStrength().setCarriedItem();
            player.trackers().dig().setCarriedItem(packet);
            player.checks().packet(packet, context.nanos());
        });
        listeners.listen(players, Play.Serverbound.CONTAINER_CLICK, (packet, player, context) -> {
            if (ClosedInventoryClick.is(packet, player.inventory())) {
                player.checks().sent(packet);
                player.packetCancels()
                        .cancel(MitigationType.INVENTORY_CLICK, packet, CancelReason.CLOSED_INVENTORY, context);
                return;
            }
            boolean followed = player.trackers().inventory().containerClick(packet);
            player.trackers().dig().containerClick(packet);
            player.trackers().mods().containerClick(packet, context.nanos());
            player.steering().menuClicked();
            player.checks().packet(packet, context.nanos());
            if (cancelsMenuClick(packet, player, context) || !followed) {
                player.packetCancels().inventoryResync().request();
            }
        });
        listeners.listen(players, Play.Serverbound.CONTAINER_CLOSE, (packet, player, context) -> {
            player.trackers().inventory().containerClose(packet);
            player.checks().packet(packet, context.nanos());
        });
        listeners.listen(players, Play.Serverbound.CONTAINER_BUTTON_CLICK, (packet, player, context) -> {
            player.trackers().inventory().containerButtonClick(packet);
            checkInventoryAction(packet, player, context);
        });
        listeners.listen(players, Play.Serverbound.SELECT_TRADE, (packet, player, context) -> {
            player.checks().packet(packet, context.nanos());
            player.trackers().inventory().selectTrade(packet);
            cancelInventoryAction(packet, player, context);
        });
        listeners.listen(players, Play.Serverbound.SET_CREATIVE_MODE_SLOT, (packet, player, context) -> {
            player.trackers().inventory().setCreativeModeSlot(packet);
            player.checks().packet(packet, context.nanos());
        });
        listeners.listen(players, Play.Serverbound.PICK_ITEM_FROM_BLOCK, InventoryListeners::checkInventoryAction);
        listeners.listen(players, Play.Serverbound.PICK_ITEM_FROM_ENTITY, InventoryListeners::checkInventoryAction);
        listeners.listen(players, SCREEN_PACKETS, InventoryListeners::checkInventoryAction);
        listeners.listen(players, Play.Serverbound.RENAME_ITEM, (packet, player, context) -> {
            if (player.trackers().mods().lookup().onPacket(packet)) {
                context.cancel();
            } else {
                checkInventoryAction(packet, player, context);
            }
        });
        listeners.listen(players, Play.Serverbound.SIGN_UPDATE, (packet, player, context) -> {
            player.signEditors().update(packet);
            checkInventoryAction(packet, player, context);
        });
    }

    private static void checkInventoryAction(ServerboundPacket packet, RookPlayer player, ListenContext context) {
        player.checks().packet(packet, context.nanos());
        cancelInventoryAction(packet, player, context);
    }

    private static boolean cancelsMenuClick(ContainerClick packet, RookPlayer player, ListenContext context) {
        if (player.clickLimit().cancelsMenuClick(packet, context.nanos())) {
            player.packetCancels()
                    .cancel(MitigationType.INVENTORY_CLICK, packet, CancelReason.of(Limit.CLICKS), context);
            return true;
        }
        return player.packetCancels().cancelIfMitigated(MitigationType.INVENTORY_CLICK, packet, context);
    }

    private static void cancelInventoryAction(ServerboundPacket packet, RookPlayer player, ListenContext context) {
        player.packetCancels().cancelIfMitigated(MitigationType.INVENTORY_CLICK, packet, context);
    }

    private static @Nullable CancelReason cancelReason(RookPlayer player, UseItem use, long nanos) {
        if (player.clickLimit().cancelsUse(UseStep.USE_ITEM, use.hand(), nanos)) {
            return CancelReason.of(Limit.CLICKS);
        }
        if (player.connectionLimits().slots().cancels(use, nanos)) {
            return CancelReason.of(Limit.SLOT_DESYNC);
        }
        return UsableItems.onlyStartsUsing(player.inventory().itemInHand(use.hand()))
                ? null
                : player.packetCancels().positionReason(MitigationType.ITEM_USE, nanos);
    }
}
